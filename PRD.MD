# 📄 Product Requirement Document (PRD): AuraTry AR (Android Native - Jetpack Compose)

> **Project Name:** AuraTry AR
> **Platform:** Android Native (Kotlin + Jetpack Compose)
> **Target Device:** Android (Optimized for iQOO / MediaTek / Snapdragon devices)
> **Target Build Time:** < 45 Minutes

---

## 1. Executive Summary

**AuraTry AR** is a native Android application that provides a live digital try-on experience on stage. The app uses **CameraX** to render a full-screen live viewfinder, overlays transparent 2D clothing assets directly over the user's torso, triggers native Android haptics, and calls **MiniMax M3** via **OpenRouter** to synthesize an instant, spoken AI stylist commentary using Android's native `TextToSpeech` engine.

---

## 2. Technical Stack & Dependencies

* **UI Framework:** Jetpack Compose + Material3
* **Camera Library:** AndroidX CameraX (`androidx.camera.camera2`, `androidx.camera.view.PreviewView`)
* **Networking:** Ktor Client or OkHttp3 + `kotlinx.serialization` (JSON parsing)
* **Audio & Haptics:** `android.speech.tts.TextToSpeech` & `android.os.VibratorManager` / `Vibrator`
* **Image Loading:** Coil for Compose (`io.coil-kt:coil-compose`)

---

## 3. Core Functional Requirements

### 3.1 Live Camera Viewfinder (`Feature_01`)

* Implement a full-screen CameraX `Preview` pipeline rendered inside Jetpack Compose using `AndroidView(factory = { PreviewView(it) })`.
* Force selector to use the rear camera (`CameraSelector.DEFAULT_BACK_CAMERA`).

### 3.2 Dynamic AR Outfit Canvas (`Feature_02`)

* Render a transparent PNG asset centered over the torso viewport area using a Compose `Box` layout.
* Implement a bottom horizontal `LazyRow` (Outfit Carousel) displaying available clothing items (`R.drawable.outfit_jacket`, `R.drawable.outfit_hoodie`).
* Highlight the active outfit card with a neon border (`Color(0xFFFF0055)`).

### 3.3 OpenRouter MiniMax M3 Integration (`Feature_03`)

When the user taps an outfit card in the `LazyRow`:

1. Trigger an asynchronous HTTP `POST` request to `[https://openrouter.ai/api/v1/chat/completions](https://openrouter.ai/api/v1/chat/completions)`.
2. Model target: `minimax/minimax-m3`.
3. Pass `extra_body` with `reasoning: { "effort": "low" }` to guarantee sub-800ms generation speeds.

#### Request JSON Payload:

```json
{
  "model": "minimax/minimax-m3",
  "extra_body": {
    "reasoning": { "effort": "low" }
  },
  "messages": [
    {
      "role": "system",
      "content": "You are an energetic, funny AI fashion stylist at a live tech hackathon. Return ONLY valid JSON with key 'pitch' containing a 1-sentence hilarious pitch under 12 words."
    },
    {
      "role": "user",
      "content": "The user just selected: [OUTFIT_NAME]. Hype it up for the stage!"
    }
  ],
  "response_format": { "type": "json_object" },
  "max_tokens": 60,
  "temperature": 0.8
}

```

### 3.4 Audio & Haptics Feedback (`Feature_04`)

* **Haptics:** Trigger `VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE)` on item click.
* **Text-To-Speech:** Pass the parsed `pitch` string to `TextToSpeech.speak(pitch, TextToSpeech.QUEUE_FLUSH, null, "UtteranceId")`.

---

## 4. UI Architecture & Jetpack Compose Layout

```
Box(modifier = Modifier.fillMaxSize()) {
    // 1. CameraX PreviewView (Full Screen Background)
    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

    // 2. Translucent AR HUD Header
    Surface(
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
        color = Color(0xCC0A0A0F),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column { Text(text = "⚡ AuraTry AR Stylist"); Text(text = aiPitchText) }
    }

    // 3. AR Clothing Overlay Layer
    Image(
        painter = painterResource(id = selectedOutfit.drawableRes),
        contentDescription = null,
        modifier = Modifier.align(Alignment.Center).size(300.dp)
    )

    // 4. Outfit Carousel Selector
    LazyRow(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
    ) {
        items(outfitList) { outfit -> OutfitCard(outfit) }
    }
}

```

---

## 5. Master Implementation Prompt for Coding Agent

Copy and paste the box below into Cursor, Claude Code, or Android Studio AI Assistant:

```text
Build a native Android application in Kotlin using Jetpack Compose for "AuraTry AR" (AI Live Outfit Try-On).

Key Technical Requirements:
1. CAMERAX PREVIEW:
   - Use CameraX to display a full-screen live rear camera feed using AndroidView and PreviewView.
   - Handle camera permissions gracefully with Accompanist Permissions or ActivityResultContracts.

2. AR OVERLAY & CAROUSEL:
   - Create a data class Outfit(val id: String, val name: String, val drawableRes: Int).
   - Display a Box containing an Image overlay positioned at the center of the screen displaying the current selected outfit drawable.
   - At the bottom, render a LazyRow showing outfit thumbnails. Apply a neon pink border (0xFFFF0055) around the selected item.

3. OPENROUTER MINIMAX M3 API INTEGRATION:
   - Create a repository function `fetchStylistPitch(outfitName: String): String` using OkHttp or Ktor.
   - Target URL: "https://openrouter.ai/api/v1/chat/completions"
   - Headers: "Authorization: Bearer <OPENROUTER_API_KEY>", "Content-Type: application/json".
   - Body JSON: Send model "minimax/minimax-m3", extra_body: { reasoning: { effort: "low" } }, response_format: { type: "json_object" }.
   - Prompt system: "You are a hilarious AI stylist. Return JSON: {\"pitch\": \"1-sentence hype line under 12 words\"}".

4. NATIVE TTS & HAPTICS:
   - Initialize android.speech.tts.TextToSpeech in MainActivity.
   - On selecting an outfit:
     a) Trigger a heavy haptic vibration using Vibrator / VibrationEffect.
     b) Fetch the pitch from OpenRouter asynchronously using Coroutines.
     c) Speak the pitch out loud using tts.speak().

5. UI DESIGN:
   - Dark Cyberpunk glassmorphic HUD card at top (Color: 0xCC0A0A0F, Border: 0xFF00FFCC).
   - Clean, production-ready, single-activity implementation.

```