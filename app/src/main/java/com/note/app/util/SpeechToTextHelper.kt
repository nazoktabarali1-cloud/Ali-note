package com.note.app.util

import android.content.Intent
import android.speech.RecognizerIntent

object SpeechToTextHelper {
    fun buildIntent(isRtl: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isRtl) "fa-IR" else "en-US")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isRtl) "صحبت کنید..." else "Speak now..."
            )
        }
    }

    fun extractText(data: Intent?): String? {
        return data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }
}
