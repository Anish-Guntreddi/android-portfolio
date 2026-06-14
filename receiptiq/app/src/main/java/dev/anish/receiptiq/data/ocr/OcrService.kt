package dev.anish.receiptiq.data.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class OcrService @Inject constructor() {

    /**
     * Runs on-device OCR on the image at [uri] and returns the recognised text.
     * Uses ML Kit TextRecognition with [TextRecognizerOptions.DEFAULT_OPTIONS].
     * Awaits the asynchronous Task via [suspendCancellableCoroutine] — no extra deps needed.
     */
    suspend fun recognize(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    cont.resume(visionText.text)
                }
                .addOnFailureListener { exception ->
                    cont.resumeWithException(exception)
                }
                .addOnCanceledListener {
                    cont.cancel()
                }
        }
    }
}
