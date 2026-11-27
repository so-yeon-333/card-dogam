package com.team2.carddogam

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.team2.carddogam.databinding.FragmentReadingBinding
import kotlinx.coroutines.launch

class ReadingFragment : Fragment() {

    private var _binding: FragmentReadingBinding? = null
    private val viewModel: ReadingViewModel by viewModels()
    private var imageUriArg: Uri? = null
    private var categoryArg: String = "NoCategory"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        categoryArg = arguments?.getString(ReadingContract.EXTRA_CATEGORY) ?: "NoCategory"
        imageUriArg = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable(ReadingContract.EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            arguments?.getParcelable(ReadingContract.EXTRA_IMAGE_URI)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentReadingBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return

        val uri = imageUriArg ?: run {
            Log.e(TAG, "Image URI extra missing from arguments")
            val ctx = context
            if (ctx != null) {
                Toast.makeText(ctx, R.string.image_uri_missing, Toast.LENGTH_SHORT).show()
            }
            parentFragmentManager.popBackStack()
            return
        }

        binding.imageViewCard.setImageURI(uri)

        binding.btnRetryGemini.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            viewModel.retry(ctx.applicationContext)
        }

        val appContext = requireContext().applicationContext
        viewModel.startReading(appContext, uri, categoryArg)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val bind = _binding ?: return@collect
                    when (state) {
                        is ReadingViewModel.UiState.Idle -> {
                            bind.progressBar.visibility = View.GONE
                            bind.txtStatus.text = getString(R.string.preparing_to_read)
                            bind.scrollOcrResult.visibility = View.GONE
                        }
                        is ReadingViewModel.UiState.Loading -> {
                            bind.progressBar.visibility = View.VISIBLE
                            bind.txtStatus.text = getString(R.string.status_reading_card)
                            bind.scrollOcrResult.visibility = View.GONE
                        }
                        is ReadingViewModel.UiState.Success -> {
                            bind.progressBar.visibility = View.GONE
                            bind.txtStatus.text = getString(R.string.status_reading_card)
                            bind.scrollOcrResult.visibility = View.GONE
                            if (!viewModel.hasNavigated) {
                                viewModel.hasNavigated = true
                                (activity as? MainActivity)?.replaceScreen(
                                    ReviewFragment.newInstance(
                                        viewModel.imageUri ?: uri,
                                        viewModel.category,
                                        state.rawResponseText
                                    )
                                )
                            }
                        }
                        is ReadingViewModel.UiState.OcrFallback -> {
                            bind.progressBar.visibility = View.GONE
                            bind.txtStatus.text = if (state.savedForLater) getString(R.string.status_ocr_saved_for_later) else getString(R.string.status_ocr_fallback)
                            bind.scrollOcrResult.visibility = View.VISIBLE
                            val formattedText = state.blocks.joinToString("\n\n") { block ->
                                val translationLine = if (block.textEn != null) {
                                    getString(R.string.ocr_block_translation, block.textEn)
                                } else {
                                    getString(R.string.ocr_translation_unavailable)
                                }
                                "${block.textKo}\n$translationLine"
                            }
                            bind.txtOcrResult.text = formattedText
                        }
                        is ReadingViewModel.UiState.Error -> {
                            bind.progressBar.visibility = View.GONE
                            bind.txtStatus.text = if (state.savedForLater) getString(R.string.status_reading_saved_for_later) else getString(R.string.status_reading_failed)
                            bind.scrollOcrResult.visibility = View.GONE
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.reading_card_title)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "ReadingFragment"

        fun newInstance(imageUri: Uri, category: String): ReadingFragment {
            return ReadingFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(ReadingContract.EXTRA_IMAGE_URI, imageUri)
                    putString(ReadingContract.EXTRA_CATEGORY, category)
                }
            }
        }
    }
}
