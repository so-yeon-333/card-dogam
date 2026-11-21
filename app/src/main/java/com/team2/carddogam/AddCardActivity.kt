package com.team2.carddogam

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.team2.carddogam.databinding.ActivityAddCardBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddCardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddCardBinding
    private var isProcessing = false
    private var isScannerLaunching = false
    private var processedImageUri: Uri? = null
    private var hasNavigated = false

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let(::processImage)
    }

    private val scannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        isScannerLaunching = false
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
            processImage(imageUri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityAddCardBinding.inflate(layoutInflater)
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
            if (uri == null) {
                showToast(R.string.image_required_error)
                return@setOnClickListener
            }
            if (binding.radioNew.isChecked) {
                showToast(R.string.new_category_not_available)
                return@setOnClickListener
            }
            val selectedCategory = when (binding.radioGroupCategory.checkedRadioButtonId) {
                R.id.radioTrainer -> "Trainer"
                R.id.radioNew -> "New"
                R.id.radioNoCat -> "NoCategory"
                else -> "Pokemon"
            }
            if (!hasNavigated) {
                hasNavigated = true
                val readingIntent = ReadingContract.createIntent(
                    this@AddCardActivity,
                    ReadingActivity::class.java,
                    uri,
                    selectedCategory
                )
                startActivity(readingIntent)
            }
        }

        savedInstanceState?.getString(STATE_PROCESSED_IMAGE_URI)?.let { uriString ->
            showProcessedImage(Uri.parse(uriString))
        }

        binding.radioGroupCategory.setOnCheckedChangeListener { _, _ ->
            updateCategorySelectionUI()
        }
        updateCategorySelectionUI()
    }

    private fun updateCategorySelectionUI() {
        val selectedId = binding.radioGroupCategory.checkedRadioButtonId
        val pokemonCard = binding.cardPokemonContainer
        val trainerCard = binding.cardTrainerContainer
        val noCatCard = binding.cardNoCatContainer

        val activeColor = getColor(R.color.forest_green)
        val inactiveColor = getColor(R.color.outline_color)
        val activeBg = getColor(R.color.pale_green_container)
        val inactiveBg = getColor(R.color.white)

        pokemonCard.strokeWidth = if (selectedId == R.id.radioPokemon) 2 else 1
        pokemonCard.strokeColor = if (selectedId == R.id.radioPokemon) activeColor else inactiveColor
        pokemonCard.setCardBackgroundColor(if (selectedId == R.id.radioPokemon) activeBg else inactiveBg)

        trainerCard.strokeWidth = if (selectedId == R.id.radioTrainer) 2 else 1
        trainerCard.strokeColor = if (selectedId == R.id.radioTrainer) activeColor else inactiveColor
        trainerCard.setCardBackgroundColor(if (selectedId == R.id.radioTrainer) activeBg else inactiveBg)

        noCatCard.strokeWidth = if (selectedId == R.id.radioNoCat) 2 else 1
        noCatCard.strokeColor = if (selectedId == R.id.radioNoCat) activeColor else inactiveColor
        noCatCard.setCardBackgroundColor(if (selectedId == R.id.radioNoCat) activeBg else inactiveBg)
        handleSharedIntentIfNeeded(savedInstanceState == null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedIntentIfNeeded(isFirstCreate = false)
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
    }

    private fun handleSharedIntentIfNeeded(isFirstCreate: Boolean) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val sharedUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (sharedUri != null) {
                if (isFirstCreate || processedImageUri == null) {
                    processSharedImage(sharedUri)
                }
            } else {
                Log.e(TAG, "Shared image URI is null")
                showToast(R.string.scanner_result_missing)
            }
        }
    }

    private fun launchDocumentScanner() {
        if (isScannerLaunching || isProcessing) {
            return
        }
        isScannerLaunching = true
        updateInputControls()

        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { error ->
                isScannerLaunching = false
                updateInputControls()
                Log.e(TAG, "Failed to start document scanner", error)
                showToast(R.string.scanner_start_failed)
            }
            .addOnCanceledListener {
                isScannerLaunching = false
                updateInputControls()
            }
    }

    private fun processImage(sourceUri: Uri) {
        val selectedCategory = when (binding.radioGroupCategory.checkedRadioButtonId) {
            R.id.radioTrainer -> "Trainer"
            R.id.radioNew -> "New"
            R.id.radioNoCat -> "NoCategory"
            else -> "Pokemon"
        }
        Log.d(TAG, "Selected category: $selectedCategory")

        lifecycleScope.launch {
            setLoading(true)
            try {
                val processedUri = withContext(Dispatchers.IO) {
                    ImageProcessor.process(this@AddCardActivity, sourceUri)
                }
                showProcessedImage(processedUri)
                Log.d(TAG, "Processed image Uri ($selectedCategory): $processedUri")

                if (!hasNavigated) {
                    hasNavigated = true
                    val intent = ReadingContract.createIntent(
                        this@AddCardActivity,
                        ReadingActivity::class.java,
                        processedUri,
                        selectedCategory
                    )
                    startActivity(intent)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Failed to process selected image", error)
                showToast(R.string.image_processing_failed)
            } finally {
                setLoading(false)
            }
        }
    }

    private fun processSharedImage(sourceUri: Uri) {
        lifecycleScope.launch {
            setLoading(true)
            try {
                val processedUri = withContext(Dispatchers.IO) {
                    ImageProcessor.process(this@AddCardActivity, sourceUri)
                }
                showProcessedImage(processedUri)
                Log.d(TAG, "Processed shared image Uri: $processedUri")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Failed to process shared image", error)
                showToast(R.string.image_processing_failed)
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        isProcessing = isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        updateInputControls()
    }

    private fun updateInputControls() {
        val inputsEnabled = !isProcessing && !isScannerLaunching
        binding.btnGallery.isEnabled = inputsEnabled
        binding.btnScan.isEnabled = inputsEnabled
        binding.btnContinue.isEnabled = inputsEnabled
    }

    private fun showProcessedImage(uri: Uri) {
        processedImageUri = uri
        binding.imagePreview.setImageURI(uri)
        binding.txtProcessedUri.text = uri.toString()
    }

    private fun showToast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val TAG = "AddCardActivity"
        private const val STATE_PROCESSED_IMAGE_URI = "processed_image_uri"
    }
}
