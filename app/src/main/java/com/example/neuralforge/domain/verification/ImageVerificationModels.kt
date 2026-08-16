package com.example.neuralforge.domain.verification

/**
 * Detailed verification report combining on-device EXIF anti-cheat forensics,
 * on-device Google ML Kit OCR text recognition, and OpenRouter AI Game Master analysis.
 *
 * @property isMetadataAuthentic   True if valid camera EXIF tags were present.
 * @property make                  Hardware manufacturer (TAG_MAKE), e.g. "vivo", "iQOO", "Google".
 * @property model                 Hardware model (TAG_MODEL), e.g. "iQOO Z11", "Pixel 8".
 * @property dateTime              Capture timestamp (TAG_DATETIME) from the image metadata.
 * @property isHardwareVerified    True if device matches event hardware rules (e.g. vivo / iQOO / authorized device).
 * @property isLiveCaptured        True if capture timestamp indicates a live shot (not an old downloaded file).
 * @property recognizedText        Full raw text extracted on-device via ML Kit.
 * @property matchedKeywords       Keywords from the quest target that were detected in the photo.
 * @property isContentPassed       True if the required quest keyword(s) were found in the recognized text.
 * @property isOverallPassed       True if both metadata & OCR verification succeeded.
 * @property feedbackMessage       Human-readable summary of the verification verdict.
 * @property aiModelUsed           The OpenRouter LLM model that evaluated this task (e.g. "minimax/minimax-01").
 * @property aiCommentary          In-character AI Game Master review returned from the OpenRouter API.
 * @property processedAtMillis     Unix epoch timestamp of the verification run.
 */
data class VerificationReport(
    val isMetadataAuthentic: Boolean,
    val make: String,
    val model: String,
    val dateTime: String?,
    val isHardwareVerified: Boolean,
    val isLiveCaptured: Boolean,
    val recognizedText: String,
    val matchedKeywords: List<String>,
    val isContentPassed: Boolean,
    val isOverallPassed: Boolean,
    val feedbackMessage: String,
    val aiModelUsed: String? = null,
    val aiCommentary: String? = null,
    val processedAtMillis: Long = System.currentTimeMillis()
)
