package com.team2.carddogam

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.team2.carddogam.databinding.FragmentAddCardBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddCardFragment : Fragment() {

    private var _binding: FragmentAddCardBinding? = null
    private var isProcessing = false
    private var isScannerLaunching = false
    private var processedImageUri: Uri? = null
    private var hasNavigated = false
    private var sharedImageUriArg: Uri? = null

    private fun categoryRadios(binding: FragmentAddCardBinding): List<RadioButton> {
        return listOf(binding.radioPokemon, binding.radioTrainer, binding.radioNew, binding.radioNoCat)
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let(::handleImageSource)
    }

    private val scannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        isScannerLaunching = false
        val binding = _binding ?: return@registerForActivityResult
        updateInputControls()
        if (activityResult.resultCode != Activity.RESULT_OK) {
            return@registerForActivityResult
        }

        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(activityResult.data)
        val imageUri = scanResult?.pages?.firstOrNull()?.imageUri
        if (imageUri == null) {
            val error = IllegalStateException("Document scanner returned no image")
            Log.e(TAG, "Document scanner returned no image", error)
            showToast(R.string.scanner_result_missing)
        } else {
            handleImageSource(imageUri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedImageUriArg = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable(ARG_SHARED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            arguments?.getParcelable(ARG_SHARED_URI)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentAddCardBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return

        binding.btnGallery.setOnClickListener {
            if (binding.radioNew.isChecked) {
                showToast(R.string.new_category_not_available)
                return@setOnClickListener
            }
            galleryLauncher.launch("image/*")
        }
        binding.btnScan.setOnClickListener {
            if (binding.radioNew.isChecked) {
                showToast(R.string.new_category_not_available)
                return@setOnClickListener
            }
            launchDocumentScanner()
        }

        binding.btnContinue.setOnClickListener {
            val uri = processedImageUri
            val ctx = context ?: return@setOnClickListener
            if (uri == null) {
                showToast(R.string.image_required_error)
                return@setOnClickListener
            }
            if (binding.radioNew.isChecked) {
                showToast(R.string.new_category_not_available)
                return@setOnClickListener
            }
            val selectedCategory = when (selectedCategoryId()) {
                R.id.radioTrainer -> "Trainer"
                R.id.radioNew -> "New"
                R.id.radioNoCat -> "NoCategory"
                else -> "Pokemon"
            }
            if (!hasNavigated) {
                hasNavigated = true
                val readingIntent = ReadingContract.createIntent(
                    ctx,
                    ReadingActivity::class.java,
                    uri,
                    selectedCategory
                )
                startActivity(readingIntent)
            }
        }

        binding.btnRetake.setOnClickListener {
            processedImageUri = null
            binding.imagePreview.setImageURI(null)
            binding.txtProcessedUri.text = getString(R.string.no_processed_image)
            updateInputControls()
        }

        savedInstanceState?.getString(STATE_PROCESSED_IMAGE_URI)?.let { uriString ->
            showProcessedImage(Uri.parse(uriString))
        }

        binding.radioPokemon.setOnClickListener { selectCategory(binding.radioPokemon) }
        binding.radioTrainer.setOnClickListener { selectCategory(binding.radioTrainer) }
        binding.radioNew.setOnClickListener { selectCategory(binding.radioNew) }
        binding.radioNoCat.setOnClickListener { selectCategory(binding.radioNoCat) }
        binding.cardPokemonContainer.setOnClickListener { selectCategory(binding.radioPokemon) }
        binding.cardTrainerContainer.setOnClickListener { selectCategory(binding.radioTrainer) }
        binding.cardNewContainer.setOnClickListener { selectCategory(binding.radioNew) }
        binding.cardNoCatContainer.setOnClickListener { selectCategory(binding.radioNoCat) }

        updateInputControls()

        if (savedInstanceState == null && sharedImageUriArg != null) {
            sharedImageUriArg?.let { handleImageSource(it) }
            sharedImageUriArg = null
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        updateCategorySelectionUI()
    }

    private fun selectedCategoryId(): Int {
        val binding = _binding ?: return R.id.radioPokemon
        return categoryRadios(binding).firstOrNull { it.isChecked }?.id ?: R.id.radioPokemon
    }

    private fun selectCategory(selected: RadioButton) {
        val binding = _binding ?: return
        categoryRadios(binding).forEach { it.isChecked = it == selected }
        updateCategorySelectionUI()
    }

    private fun updateCategorySelectionUI() {
        val binding = _binding ?: return
        val selectedId = selectedCategoryId()
        val pokemonCard = binding.cardPokemonContainer
        val trainerCard = binding.cardTrainerContainer
        val noCatCard = binding.cardNoCatContainer
        val ctx = context ?: return

        val activeColor = ContextCompat.getColor(ctx, R.color.forest_green)
        val inactiveColor = ContextCompat.getColor(ctx, R.color.outline_color)
        val activeBg = ContextCompat.getColor(ctx, R.color.pale_green_container)
        val inactiveBg = ContextCompat.getColor(ctx, R.color.white)

        pokemonCard.strokeWidth = if (selectedId == R.id.radioPokemon) 2 else 1
        pokemonCard.strokeColor = if (selectedId == R.id.radioPokemon) activeColor else inactiveColor
        pokemonCard.setCardBackgroundColor(if (selectedId == R.id.radioPokemon) activeBg else inactiveBg)

        trainerCard.strokeWidth = if (selectedId == R.id.radioTrainer) 2 else 1
        trainerCard.strokeColor = if (selectedId == R.id.radioTrainer) activeColor else inactiveColor
        trainerCard.setCardBackgroundColor(if (selectedId == R.id.radioTrainer) activeBg else inactiveBg)

        noCatCard.strokeWidth = if (selectedId == R.id.radioNoCat) 2 else 1
        noCatCard.strokeColor = if (selectedId == R.id.radioNoCat) activeColor else inactiveColor
        noCatCard.setCardBackgroundColor(if (selectedId == R.id.radioNoCat) activeBg else inactiveBg)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        processedImageUri?.let { uri ->
            outState.putString(STATE_PROCESSED_IMAGE_URI, uri.toString())
        }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        hasNavigated = false
        (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.add_card_title)
    }

    private fun launchDocumentScanner() {
        if (isScannerLaunching || isProcessing) {
            return
        }
        isScannerLaunching = true
        updateInputControls()

        val act = activity ?: return
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(act)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { error ->
                isScannerLaunching = false
                val binding = _binding ?: return@addOnFailureListener
                updateInputControls()
                Log.e(TAG, "Failed to start document scanner", error)
                showToast(R.string.scanner_start_failed)
            }
            .addOnCanceledListener {
                isScannerLaunching = false
                val binding = _binding ?: return@addOnCanceledListener
                updateInputControls()
            }
    }

    private fun handleImageSource(sourceUri: Uri) {
        val appContext = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            setLoading(true)
            try {
                val processedUri = withContext(Dispatchers.IO) {
                    ImageProcessor.process(appContext, sourceUri)
                }
                val binding = _binding ?: return@launch
                showProcessedImage(processedUri)
                Log.d(TAG, "Processed image Uri: $processedUri")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Failed to process image", error)
                showToast(R.string.image_processing_failed)
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        isProcessing = isLoading
        val binding = _binding ?: return
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        updateInputControls()
    }

    private fun updateInputControls() {
        val binding = _binding ?: return
        val inputsEnabled = !isProcessing && !isScannerLaunching
        val hasImage = processedImageUri != null
        binding.btnGallery.isEnabled = inputsEnabled
        binding.btnGallery.visibility = if (hasImage) View.GONE else View.VISIBLE
        binding.btnScan.isEnabled = inputsEnabled
        binding.btnScan.visibility = if (hasImage) View.GONE else View.VISIBLE

        binding.btnContinue.isEnabled = inputsEnabled && hasImage
        binding.btnContinue.visibility = if (hasImage) View.VISIBLE else View.GONE
        binding.btnRetake.isEnabled = inputsEnabled && hasImage
        binding.btnRetake.visibility = if (hasImage) View.VISIBLE else View.GONE
    }

    private fun showProcessedImage(uri: Uri) {
        val binding = _binding ?: return
        processedImageUri = uri
        binding.imagePreview.setImageURI(uri)
        binding.txtProcessedUri.text = uri.toString()
        updateInputControls()
    }

    private fun showToast(messageRes: Int) {
        val ctx = context ?: return
        Toast.makeText(ctx, messageRes, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "AddCardFragment"
        private const val STATE_PROCESSED_IMAGE_URI = "processed_image_uri"
        private const val ARG_SHARED_URI = "arg_shared_uri"

        fun newInstance(sharedImageUri: Uri?): AddCardFragment {
            return AddCardFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(ARG_SHARED_URI, sharedImageUri)
                }
            }
        }
    }
}
