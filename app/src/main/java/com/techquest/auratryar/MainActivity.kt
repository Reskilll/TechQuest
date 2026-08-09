package com.techquest.auratryar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

// Data Class for Outfits
data class Outfit(val id: String, val name: String, val drawableRes: Int)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private var isTtsInitialized = false
    private val client = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize TextToSpeech
        tts = TextToSpeech(this, this)
        
        val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted: Boolean ->
            if (isGranted) {
                setupUI()
            } else {
                Log.e("AuraTry", "Camera permission denied")
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            setupUI()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun setupUI() {
        val outfits = listOf(
            Outfit("1", "Cyber Jacket", R.drawable.outfit_jacket),
            Outfit("2", "Neon Hoodie", R.drawable.outfit_hoodie)
        )

        setContent {
            MaterialTheme {
                AuraTryScreen(
                    outfits = outfits,
                    onOutfitSelected = { outfit ->
                        triggerHapticFeedback()
                        fetchAndSpeakPitch(outfit.name)
                    }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsInitialized = true
            }
        }
    }

    private fun triggerHapticFeedback() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (vibrator.hasVibrator()) {
            val effect = VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(effect)
        }
    }

    private fun fetchAndSpeakPitch(outfitName: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Ensure you set your API Key securely in production
                val apiKey = BuildConfig.OPENROUTER_API_KEY
                
                val jsonBody = JSONObject().apply {
                    put("model", "minimax/minimax-m3")
                    val reasoning = JSONObject().apply { put("effort", "low") }
                    put("extra_body", JSONObject().apply { put("reasoning", reasoning) })
                    
                    val messages = org.json.JSONArray()
                    messages.put(JSONObject().apply {
                        put("role", "system")
                        put("content", "You are an energetic, funny AI fashion stylist at a live tech hackathon. Return ONLY valid JSON with key 'pitch' containing a 1-sentence hilarious pitch under 12 words.")
                    })
                    messages.put(JSONObject().apply {
                        put("role", "user")
                        put("content", "The user just selected: $outfitName. Hype it up for the stage!")
                    })
                    put("messages", messages)
                    
                    put("response_format", JSONObject().apply { put("type", "json_object") })
                    put("max_tokens", 60)
                    put("temperature", 0.8)
                }

                val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())
                
                val request = Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    responseBody?.let {
                        val responseJson = JSONObject(it)
                        val contentString = responseJson.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
                        
                        // Parse inner JSON
                        val innerJson = JSONObject(contentString)
                        val pitch = innerJson.optString("pitch", "Looking fresh!")
                        
                        withContext(Dispatchers.Main) {
                            if (isTtsInitialized) {
                                tts.speak(pitch, TextToSpeech.QUEUE_FLUSH, null, "PitchUtterance")
                            }
                        }
                    }
                } else {
                    Log.e("AuraTry", "API call failed: ${response.code}")
                }
            } catch (e: Exception) {
                Log.e("AuraTry", "Error fetching pitch", e)
            }
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}

@Composable
fun AuraTryScreen(outfits: List<Outfit>, onOutfitSelected: (Outfit) -> Unit) {
    var selectedOutfit by remember { mutableStateOf(outfits.first()) }
    var aiPitchText by remember { mutableStateOf("Ready to scan...") }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. CameraX PreviewView (Full Screen Background)
        CameraPreviewView(modifier = Modifier.fillMaxSize())

        // 2. Translucent AR HUD Header
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
            color = Color(0xCC0A0A0F),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "⚡ AuraTry AR Stylist",
                    color = Color(0xFF00FFCC),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = aiPitchText,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }

        // 3. AR Clothing Overlay Layer
        Image(
            painter = painterResource(id = selectedOutfit.drawableRes),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(300.dp)
        )

        // 4. Outfit Carousel Selector
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(outfits) { outfit ->
                OutfitCard(
                    outfit = outfit,
                    isSelected = selectedOutfit.id == outfit.id,
                    onClick = {
                        selectedOutfit = outfit
                        aiPitchText = "Generating hype..."
                        onOutfitSelected(outfit)
                    }
                )
            }
        }
    }
}

@Composable
fun OutfitCard(outfit: Outfit, isSelected: Boolean, onClick: () -> Unit) {
    val borderColor = if (isSelected) Color(0xFFFF0055) else Color.Transparent
    
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x88000000))
            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = outfit.drawableRes),
            contentDescription = outfit.name,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CameraPreviewView(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )
                } catch (e: Exception) {
                    Log.e("AuraTry", "Camera bind failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = modifier
    )
}
