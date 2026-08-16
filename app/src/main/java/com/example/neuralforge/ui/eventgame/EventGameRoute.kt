package com.example.neuralforge.ui.eventgame

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.example.neuralforge.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neuralforge.domain.game.DynamicQuest
import com.example.neuralforge.domain.game.EventGameUiState
import com.example.neuralforge.domain.verification.VerificationReport
import com.example.neuralforge.ui.components.GridBackground
import com.example.neuralforge.ui.theme.Amber
import com.example.neuralforge.ui.theme.Black800
import com.example.neuralforge.ui.theme.Black900
import com.example.neuralforge.ui.theme.Cyan
import com.example.neuralforge.ui.theme.CyberBlue
import com.example.neuralforge.ui.theme.CyberGreen
import com.example.neuralforge.ui.theme.CyberYellow
import com.example.neuralforge.ui.theme.ElectricBlue
import com.example.neuralforge.ui.theme.MagentaAccent
import com.example.neuralforge.ui.theme.NeonGreen
import com.example.neuralforge.ui.theme.CyberRed
import kotlinx.coroutines.flow.collectLatest
import java.io.File

// ── Route (wires ViewModel + side-effects) ──────────────────────────────

@Composable
fun EventGameRoute() {
    val factory = remember { EventGameViewModel.factory() }
    val viewModel: EventGameViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var activePhotoUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = activePhotoUri
            if (uri != null) {
                viewModel.verifyCapturedPhoto(context, uri)
            }
        }
    }

    fun launchCameraWithForensics() {
        try {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED

            val uri = createTempImageUri(context)
            activePhotoUri = uri

            if (!hasPermission) {
                return
            }

            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                clipData = ClipData.newRawUri("photo", uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val resolved = context.packageManager.queryIntentActivities(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            for (resolveInfo in resolved) {
                context.grantUriPermission(
                    resolveInfo.activityInfo.packageName,
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            cameraLauncher.launch(intent)
        } catch (error: ActivityNotFoundException) {
            viewModel.onCameraLaunchError("No camera application found on this device.")
        } catch (e: Exception) {
            viewModel.onCameraLaunchError("Could not launch camera: ${e.message}")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCameraWithForensics()
        } else {
            viewModel.onCameraLaunchError("Camera permission is required to scan and verify the quest. Please grant Camera permission in Settings.")
        }
    }

    fun requestCameraOrLaunch() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchCameraWithForensics()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                EventGameEffect.LaunchCamera -> {
                    requestCameraOrLaunch()
                }
            }
        }
    }

    EventGameScreen(
        state = state,
        onContextChanged = viewModel::onEventContextChanged,
        onGenerateQuest = viewModel::generateDynamicQuest,
        onLaunchCamera = { requestCameraOrLaunch() }
    )
}

private fun createTempImageUri(context: Context): Uri {
    val photoDir = File(context.cacheDir, "quest_photos").apply { mkdirs() }
    val file = File(photoDir, "quest_capture_${System.currentTimeMillis()}.jpg")
    if (file.exists()) {
        file.delete()
    }
    file.createNewFile()
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

// ── Screen layout ───────────────────────────────────────────────────────

@Composable
private fun EventGameScreen(
    state: EventGameUiState,
    onContextChanged: (String) -> Unit,
    onGenerateQuest: () -> Unit,
    onLaunchCamera: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black900)
    ) {
        GridBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EventGameHeader(state)
            ContextInputPanel(
                eventContext = state.eventContext,
                isLoading = state.isLoading,
                onContextChanged = onContextChanged,
                onGenerateQuest = onGenerateQuest
            )

            if (state.errorMessage != null) {
                ErrorBanner(state.errorMessage)
            }

            AnimatedVisibility(
                visible = state.activeQuest != null,
                enter = fadeIn() + slideInVertically { it / 2 }
            ) {
                state.activeQuest?.let { quest ->
                    ActiveQuestCard(
                        quest = quest,
                        isVerifying = state.isVerifying,
                        onLaunchCamera = onLaunchCamera
                    )
                }
            }

            // Live On-Device Anti-Cheat & ML Kit Verification Report
            AnimatedVisibility(
                visible = state.verificationReport != null || state.isVerifying,
                enter = fadeIn() + slideInVertically { it / 2 }
            ) {
                if (state.isVerifying) {
                    VerifyingProgressCard()
                } else {
                    state.verificationReport?.let { report ->
                        VerificationReportCard(report = report)
                    }
                }
            }

            if (state.questHistory.size > 1) {
                QuestHistoryPanel(
                    history = state.questHistory.dropLast(1).reversed()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

// ── Header ──────────────────────────────────────────────────────────────

@Composable
private fun EventGameHeader(state: EventGameUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "NeuralForge Logo",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, CyberBlue.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                )
                Column {
                    Text(
                        text = "EVENT QUEST",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                    Text(
                        text = state.aiConnectionLabel,
                        color = CyberBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                color = CyberBlue.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, CyberBlue),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "EVENTMASTER",
                    color = CyberBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // OpenRouter Model Engine Selector (MiniMax M3 / DeepSeek V4 Pro / Flash)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AI Model Engine:",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            com.example.neuralforge.ui.components.ModelEngineSelectorPill()
        }

        Text(
            text = "Type the live event context below and ask EventMaster for an autonomous real-world quest.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

// ── Context Input Panel ─────────────────────────────────────────────────

@Composable
private fun ContextInputPanel(
    eventContext: String,
    isLoading: Boolean,
    onContextChanged: (String) -> Unit,
    onGenerateQuest: () -> Unit
) {
    EventPanel {
        Text(
            text = "Game Master Event Context",
            color = CyberBlue,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = eventContext,
            onValueChange = onContextChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "e.g. We are at the iQOO hackathon. The player needs to find the iQOO Z11 phone or talk to a moderator.",
                    color = Color.White.copy(alpha = 0.3f),
                    fontSize = 12.sp
                )
            },
            minLines = 3,
            maxLines = 6,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberBlue,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                cursorColor = CyberBlue
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onGenerateQuest,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberBlue,
                contentColor = Color.Black,
                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                disabledContentColor = Color.White.copy(alpha = 0.48f)
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("EventMaster is thinking…", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            } else {
                Text("⚔ Ask EventMaster for a Quest", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Active Quest Card ───────────────────────────────────────────────────

@Composable
private fun ActiveQuestCard(
    quest: DynamicQuest,
    isVerifying: Boolean,
    onLaunchCamera: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // NPC action badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EventMaster",
                    color = CyberBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Surface(
                    color = ElectricBlue.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, ElectricBlue),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = quest.npcAction,
                        color = ElectricBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // NPC dialogue
            Surface(
                color = CyberBlue.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "\"${quest.dialogue}\"",
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quest instructions
            Text(
                text = "YOUR TASK",
                color = CyberGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = quest.questInstructions,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Camera button with Anti-Cheat & ML Kit validation badge
            Button(
                onClick = onLaunchCamera,
                enabled = !isVerifying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberGreen,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = "📷 Scan & Verify with On-Device AI",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ── Verification Card (EXIF + ML Kit OCR) ───────────────────────────────

@Composable
private fun VerifyingProgressCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, CyberYellow),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = CyberYellow
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Zero-Trust Verification in Progress…",
                    color = CyberYellow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Extracting EXIF forensics & running on-device ML Kit OCR…",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun VerificationReportCard(report: VerificationReport) {
    val accentColor = if (report.isOverallPassed) CyberGreen else CyberRed

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, accentColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (report.isOverallPassed) "🛡️ TASK AUTHENTICATED" else "❌ TASK VERIFICATION FAILED",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Surface(
                    color = accentColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, accentColor),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (report.isOverallPassed) "VERIFIED" else "REJECTED",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1. Hardware Forensics (EXIF)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White.copy(alpha = 0.04f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "1. EXIF Hardware Anti-Cheat",
                        color = CyberBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Device: ${report.make} ${report.model}",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = "• Timestamp: ${report.dateTime ?: "Live Capture"}",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (report.isHardwareVerified) "• Hardware: Event Authorized (vivo/iQOO)" else "• Hardware: Direct Camera Stream",
                        color = if (report.isHardwareVerified) CyberGreen else Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. On-Device Vision (ML Kit OCR)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White.copy(alpha = 0.04f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "2. On-Device ML Kit OCR",
                        color = CyberYellow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (report.matchedKeywords.isNotEmpty()) {
                            "• Matched Target: [${report.matchedKeywords.joinToString(", ")}]"
                        } else {
                            "• Matched Target: Scanned image content"
                        },
                        color = if (report.isContentPassed) CyberGreen else CyberYellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (report.recognizedText.isNotBlank()) {
                        Text(
                            text = "• Extracted text: \"${report.recognizedText.take(60).replace("\n", " ")}…\"",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. OpenRouter AI Evaluation (Token Usage Tracked)
            if (report.aiCommentary != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ElectricBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. OpenRouter AI Game Master",
                                color = ElectricBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            report.aiModelUsed?.let { model ->
                                Surface(
                                    color = ElectricBlue.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = model,
                                        color = ElectricBlue,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"${report.aiCommentary}\"",
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Privacy / Zero-Trust Badge
            Text(
                text = "🔒 Zero-Trust Privacy: Local image analysis with cloud LLM Game Master scoring.",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 10.sp,
                lineHeight = 13.sp
            )
        }
    }
}

// ── Quest History ───────────────────────────────────────────────────────

@Composable
private fun QuestHistoryPanel(history: List<DynamicQuest>) {
    EventPanel {
        Text(
            text = "Quest History",
            color = CyberBlue,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        history.forEachIndexed { index, quest ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (index < history.lastIndex) 8.dp else 0.dp),
                color = Color.White.copy(alpha = 0.04f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = quest.dialogue,
                        color = CyberBlue.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = quest.questInstructions,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ── Error Banner ────────────────────────────────────────────────────────

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF330000).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color(0xFFFF6B8A)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = message,
            color = Color(0xFFFF6B8A),
            fontSize = 12.sp,
            modifier = Modifier.padding(12.dp)
        )
    }
}

// ── Shared panel container ──────────────────────────────────────────────

@Composable
private fun EventPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}
