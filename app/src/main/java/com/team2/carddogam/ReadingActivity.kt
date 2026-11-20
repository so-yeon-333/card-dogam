package com.team2.carddogam

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.team2.carddogam.databinding.ActivityReadingBinding
import kotlinx.coroutines.launch

class ReadingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReadingBinding
    private val viewModel: ReadingViewModel by viewModels()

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

        val category = intent.getStringExtra(ReadingContract.EXTRA_CATEGORY) ?: run {
            Log.e(TAG, "EXTRA_CATEGORY missing from intent, defaulting to NoCategory")
            "NoCategory"
        }

        val imageUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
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

        binding.btnRetryGemini.setOnClickListener {
            viewModel.retry(applicationContext)
        }

        // Start reading via ViewModel if not already started
        viewModel.startReading(applicationContext, imageUri, category)

        // Observe ViewModel state
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is ReadingViewModel.UiState.Idle -> {
                            binding.progressBar.visibility = View.GONE
                            binding.txtStatus.text = getString(R.string.preparing_to_read)
                            binding.scrollOcrResult.visibility = View.GONE
                        }
                        is ReadingViewModel.UiState.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                            binding.txtStatus.text = getString(R.string.status_reading_card)
                            binding.scrollOcrResult.visibility = View.GONE
                        }
                        is ReadingViewModel.UiState.Success -> {
                            binding.progressBar.visibility = View.GONE
                            binding.txtStatus.text = getString(R.string.status_reading_card)
                            binding.scrollOcrResult.visibility = View.GONE
                            if (!viewModel.hasNavigated) {
                                viewModel.hasNavigated = true
                                val reviewIntent = ReviewContract.createIntent(
                                    this@ReadingActivity,
                                    viewModel.imageUri ?: imageUri,
                                    viewModel.category,
                                    state.rawResponseText
                                )
                                startActivity(reviewIntent)
                                finish()
                            }
                        }
                        is ReadingViewModel.UiState.OcrFallback -> {
                            binding.progressBar.visibility = View.GONE
                            binding.txtStatus.text = getString(R.string.status_ocr_fallback)
                            binding.scrollOcrResult.visibility = View.VISIBLE
                            val formattedText = state.blocks.joinToString("\n\n") { block ->
                                val translationLine = if (block.textEn != null) {
                                    getString(R.string.ocr_block_translation, block.textEn)
                                } else {
                                    getString(R.string.ocr_translation_unavailable)
                                }
                                "${block.textKo}\n$translationLine"
                            }
                            binding.txtOcrResult.text = formattedText
                        }
                        is ReadingViewModel.UiState.Error -> {
                            binding.progressBar.visibility = View.GONE
                            binding.txtStatus.text = getString(R.string.status_reading_failed)
                            binding.scrollOcrResult.visibility = View.GONE
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "ReadingActivity"
    }
}
