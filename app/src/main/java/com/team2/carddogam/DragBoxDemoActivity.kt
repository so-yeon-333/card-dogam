package com.team2.carddogam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DragBoxDemoActivity : AppCompatActivity() {

    private lateinit var cropView: DragBoxCropView
    private lateinit var btnSelectImage: Button
    private lateinit var btnRunOcr: Button
    private lateinit var txtResult: TextView

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { loadBitmap(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_drag_box_demo)

        cropView = findViewById(R.id.cropView)
        btnSelectImage = findViewById(R.id.btnSelectImage)
        btnRunOcr = findViewById(R.id.btnRunOcr)
        txtResult = findViewById(R.id.txtResult)

        btnSelectImage.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        btnRunOcr.setOnClickListener {
            runOcrOnSelection()
        }
    }

    private fun loadBitmap(uri: Uri) {
        lifecycleScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (bitmap != null) {
                    cropView.setImageBitmap(bitmap)
                    btnRunOcr.isEnabled = true
                    txtResult.text = "Image loaded. Drag a box over the text you want to recognize."
                } else {
                    Toast.makeText(this@DragBoxDemoActivity, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading bitmap", e)
                Toast.makeText(this@DragBoxDemoActivity, "Error loading image: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun runOcrOnSelection() {
        val croppedBitmap = cropView.getCroppedBitmap()
        if (croppedBitmap == null) {
            Toast.makeText(this, "Please drag a valid selection box first (min 10x10px)", Toast.LENGTH_SHORT).show()
            return
        }

        txtResult.text = "Running OCR on cropped region..."
        btnRunOcr.isEnabled = false

        lifecycleScope.launch {
            try {
                val blocks = withContext(Dispatchers.IO) {
                    OcrFallback.readKoreanBlocks(croppedBitmap)
                }
                if (blocks.isNotEmpty()) {
                    val recognizedText = blocks.joinToString("\n")
                    txtResult.text = "OCR Success:\n$recognizedText"
                } else {
                    txtResult.text = "OCR Result: No text recognized in selected region."
                }
            } catch (e: Exception) {
                Log.e(TAG, "OCR failed", e)
                txtResult.text = "OCR Error: ${e.message}"
            } finally {
                btnRunOcr.isEnabled = true
                if (!croppedBitmap.isRecycled) {
                    croppedBitmap.recycle()
                }
            }
        }
    }

    companion object {
        private const val TAG = "DragBoxDemoActivity"
    }
}
