package dev.anish.receiptiq.ui.capture

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class CaptureViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    fun createCaptureFile(): File {
        val cacheDir = context.cacheDir
        val ts = System.currentTimeMillis()
        return File(cacheDir, "capture-$ts.jpg")
    }
}
