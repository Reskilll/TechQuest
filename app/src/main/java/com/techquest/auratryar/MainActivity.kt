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

    // Colors based on OriginOS Premium Speedtech
    val Obsidian = Color(0xFF0A0A0F)
    val CharcoalGlass = Color(0xBF14141E)
    val Cyan = Color(0xFF00FFCC)
    val Crimson = Color(0xFFFF0055)
    val Gold = Color(0xFFFFD700)
    val Titanium = Color(0xFF8A8A9E)

    Box(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        // 1. CameraX PreviewView
        CameraPreviewView(modifier = Modifier.fillMaxSize())
        
        // Dark Overlay for Camera Stream
        Box(modifier = Modifier.fillMaxSize().background(Obsidian.copy(alpha = 0.4f)))

        // 2. Telemetry Grid Layer
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            // REC Indicator
            Row(modifier = Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(Cyan, androidx.compose.foundation.shape.CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
                Text("REC", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
            
            // FPS Counter
            Text(
                "AI NPU 60 FPS", 
                modifier = Modifier.align(Alignment.TopEnd),
                color = Cyan, 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold, 
                letterSpacing = 2.sp
            )
            
            // P2P and AR Status
            Text(
                "P2P SYNC 12ms", 
                modifier = Modifier.align(Alignment.BottomStart),
                color = Titanium, 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold, 
                letterSpacing = 2.sp
            )
            Text(
                "AR: ON", 
                modifier = Modifier.align(Alignment.BottomEnd),
                color = Titanium, 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold, 
                letterSpacing = 2.sp
            )
        }

        // 3. Center AR Reticle & Clothing Overlay Layer
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(280.dp, 380.dp),
            contentAlignment = Alignment.Center
        ) {
            // Corner brackets
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bracketSize = 24.dp.toPx()
                val strokeWidth = 2.dp.toPx()
                val color = Cyan.copy(alpha = 0.6f)
                
                // Top Left
                drawLine(color, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(bracketSize, 0f), strokeWidth)
                drawLine(color, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(0f, bracketSize), strokeWidth)
                // Top Right
                drawLine(color, androidx.compose.ui.geometry.Offset(size.width, 0f), androidx.compose.ui.geometry.Offset(size.width - bracketSize, 0f), strokeWidth)
                drawLine(color, androidx.compose.ui.geometry.Offset(size.width, 0f), androidx.compose.ui.geometry.Offset(size.width, bracketSize), strokeWidth)
                // Bottom Left
                drawLine(color, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(bracketSize, size.height), strokeWidth)
                drawLine(color, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(0f, size.height - bracketSize), strokeWidth)
                // Bottom Right
                drawLine(color, androidx.compose.ui.geometry.Offset(size.width, size.height), androidx.compose.ui.geometry.Offset(size.width - bracketSize, size.height), strokeWidth)
                drawLine(color, androidx.compose.ui.geometry.Offset(size.width, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height - bracketSize), strokeWidth)
            }
            
            // Center Crosshair
            Box(modifier = Modifier.size(8.dp).background(Cyan.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape))

            // AR Asset Placeholder
            Image(
                painter = painterResource(id = selectedOutfit.drawableRes),
                contentDescription = null,
                modifier = Modifier.size(260.dp)
            )
        }

        // 4. Translucent AR HUD Header
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
            color = CharcoalGlass,
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(16.dp, 16.dp).background(Cyan))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AURATRY AR // STYLIST",
                            color = Titanium,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Cyan.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .border(1.dp, Cyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(Cyan, androidx.compose.foundation.shape.CircleShape))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("NPU ACTIVE", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                Row(crossAxisAlignment = CrossAxisAlignment.Start) {
                    Text("✨", fontSize = 20.sp, modifier = Modifier.padding(top = 2.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = aiPitchText,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // 5. Outfit Carousel Selector (OriginOS Component Dock)
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            items(outfits) { outfit ->
                OutfitCard(
                    outfit = outfit,
                    isSelected = selectedOutfit.id == outfit.id,
                    onClick = {
                        selectedOutfit = outfit
                        aiPitchText = "Scanning matrix vectors..."
                        onOutfitSelected(outfit)
                    }
                )
            }
        }
    }
}

@Composable
fun OutfitCard(outfit: Outfit, isSelected: Boolean, onClick: () -> Unit) {
    val Crimson = Color(0xFFFF0055)
    val Cyan = Color(0xFF00FFCC)
    val CharcoalGlass = Color(0xBF14141E)
    val Titanium = Color(0xFF8A8A9E)

    val borderColor = if (isSelected) Crimson else Cyan.copy(alpha = 0.2f)
    val yOffset = if (isSelected) (-12).dp else 0.dp
    val opacity = if (isSelected) 1f else 0.6f
    
    Box(
        modifier = Modifier
            .offset(y = yOffset)
            .size(100.dp, 130.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CharcoalGlass)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-20).dp)
                    .background(Crimson, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("ACTIVE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(Color.White.copy(alpha = if (isSelected) 0.15f else 0.05f), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = outfit.name,
                color = if (isSelected) Color.White else Titanium,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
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
