package com.team2.carddogam

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.team2.carddogam.databinding.ActivityReadingBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReadingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReadingBinding
    private var imageUri: Uri? = null
    private lateinit var category: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReadingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val initialLeft = binding.main.paddingLeft
        val initialTop = binding.main.paddingTop
        val initialRight = binding.main.paddingRight
        val initialBottom = binding.main.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                initialLeft + systemBars.left,
                initialTop + systemBars.top,
                initialRight + systemBars.right,
                initialBottom + systemBars.bottom
            )
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        category = intent.getStringExtra(ReadingContract.EXTRA_CATEGORY) ?: run {
            Log.e(TAG, "EXTRA_CATEGORY missing from intent, defaulting to NoCategory")
            "NoCategory"
        }
        Log.d(TAG, "Category: $category")

        imageUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(ReadingContract.EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(ReadingContract.EXTRA_IMAGE_URI)
        }

        if (imageUri == null) {
            Log.e(TAG, "Image URI extra missing from intent")
            Toast.makeText(this, R.string.image_uri_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.imageViewCard.setImageURI(imageUri)

        if (savedInstanceState == null) {
            startGeminiReading()
        }
    }

    private fun startGeminiReading() {
        val uri = imageUri ?: return
        binding.progressBar.visibility = View.VISIBLE
        binding.txtStatus.text = getString(R.string.status_reading_card)

        lifecycleScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }

                if (bitmap == null) {
                    val error = IllegalStateException("Failed to decode bitmap from URI: $uri")
                    Log.e(TAG, "Failed to decode bitmap from URI", error)
                    binding.progressBar.visibility = View.GONE
                    binding.txtStatus.text = getString(R.string.status_reading_failed)
                    return@launch
                }

                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.5-flash-lite")

                val response = model.generateContent(
                    content {
                        image(bitmap)
                        text(CardPrompt.TEXT)
                    }
                )

                val rawResponseText = response.text
                if (rawResponseText == null) {
                    Log.e(TAG, "Gemini response text is null")
                    binding.progressBar.visibility = View.GONE
                    binding.txtStatus.text = getString(R.string.status_reading_failed)
                    return@launch
                }

                Log.d("Reading", rawResponseText)
                val cardInfo = CardInfoParser.parse(rawResponseText)
                if (cardInfo != null) {
                    Log.d("Reading", "Parsed: $cardInfo")
                    val reviewIntent = ReviewContract.createIntent(
                        this@ReadingActivity,
                        uri,
                        category,
                        rawResponseText
                    )
                    startActivity(reviewIntent)
                    finish()
                } else {
                    Log.e(TAG, "Could not parse CardInfo")
                    binding.progressBar.visibility = View.GONE
                    binding.txtStatus.text = getString(R.string.status_reading_failed)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Failed to read card with Gemini", error)
                binding.progressBar.visibility = View.GONE
                binding.txtStatus.text = getString(R.string.status_reading_failed)
            }
        }
    }

    companion object {
        private const val TAG = "ReadingActivity"
    }
}
