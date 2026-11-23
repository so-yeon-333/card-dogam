package com.team2.carddogam

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
    private var originalImageUri: Uri? = null
    private var processedImageUri: Uri? = null
    private var lastAdjustedPoints: FloatArray? = null
    private var isCropApplied = false
    private var hasNavigated = false
    private val categoryRadios by lazy { listOf(binding.radioPokemon, binding.radioTrainer, binding.radioNew, binding.radioNoCat) }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let(::handleImageSource)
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
            handleImageSource(imageUri)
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
            val selectedCategory = when (selectedCategoryId()) {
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

        binding.btnAdjustRegion.setOnClickListener {
            showAdjustRegionDialog()
        }

        binding.btnResetCrop.setOnClickListener {
            val orig = originalImageUri
            if (orig != null) {
                lastAdjustedPoints = null
                isCropApplied = false
                handleImageSource(orig)
            }
        }

        binding.btnRetake.setOnClickListener {
            originalImageUri = null
            processedImageUri = null
            lastAdjustedPoints = null
            isCropApplied = false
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
        updateCategorySelectionUI()
        updateInputControls()
        handleSharedIntentIfNeeded(savedInstanceState == null)
    }

    private fun selectedCategoryId(): Int = categoryRadios.firstOrNull { it.isChecked }?.id ?: R.id.radioPokemon

    private fun selectCategory(selected: RadioButton) {
        categoryRadios.forEach { it.isChecked = it == selected }
        updateCategorySelectionUI()
    }

    private fun updateCategorySelectionUI() {
        val selectedId = selectedCategoryId()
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

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        updateCategorySelectionUI()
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
                    handleImageSource(sharedUri)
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

    private fun handleImageSource(sourceUri: Uri) {
        originalImageUri = sourceUri
        lastAdjustedPoints = null
        isCropApplied = false
        lifecycleScope.launch {
            setLoading(true)
            try {
                val processedUri = withContext(Dispatchers.IO) {
                    ImageProcessor.process(this@AddCardActivity, sourceUri)
                }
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

    private fun showAdjustRegionDialog() {
        val origUri = originalImageUri ?: processedImageUri ?: return
        val cropView = DragBoxCropView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                800
            )
        }

        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                contentResolver.openInputStream(origUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
            if (bitmap != null) {
                cropView.setImageBitmap(bitmap)
                val pts = lastAdjustedPoints
                if (pts != null) {
                    cropView.setNormalizedPoints(pts)
                } else {
                    cropView.initDefaultSelection()
                }
            }
        }

        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            addView(cropView)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_adjust_region_title)
            .setView(container)
            .setPositiveButton(R.string.btn_apply_crop) { _, _ ->
                val cropped = cropView.getCroppedBitmap()
                if (cropped == null) {
                    Toast.makeText(this, R.string.error_select_valid_region, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                lastAdjustedPoints = cropView.getNormalizedPoints()
                isCropApplied = true
                lifecycleScope.launch {
                    setLoading(true)
                    try {
                        val newProcessedUri = withContext(Dispatchers.IO) {
                            ImageProcessor.saveBitmapToCache(this@AddCardActivity, cropped)
                        }
                        showProcessedImage(newProcessedUri)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Failed to save adjusted crop", e)
                        showToast(R.string.image_processing_failed)
                    } finally {
                        setLoading(false)
                        if (!cropped.isRecycled) {
                            cropped.recycle()
                        }
                    }
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun setLoading(isLoading: Boolean) {
        isProcessing = isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        updateInputControls()
    }

    private fun updateInputControls() {
        val inputsEnabled = !isProcessing && !isScannerLaunching
        val hasImage = processedImageUri != null
        binding.btnGallery.isEnabled = inputsEnabled
        binding.btnGallery.visibility = if (hasImage) View.GONE else View.VISIBLE
        binding.btnScan.isEnabled = inputsEnabled
        binding.btnScan.visibility = if (hasImage) View.GONE else View.VISIBLE

        binding.btnContinue.isEnabled = inputsEnabled && hasImage
        binding.btnContinue.visibility = if (hasImage) View.VISIBLE else View.GONE
        binding.btnAdjustRegion.isEnabled = inputsEnabled && hasImage
        binding.btnAdjustRegion.visibility = if (hasImage) View.VISIBLE else View.GONE
        binding.btnResetCrop.isEnabled = inputsEnabled && hasImage && isCropApplied
        binding.btnResetCrop.visibility = if (hasImage && isCropApplied) View.VISIBLE else View.GONE
        binding.btnRetake.isEnabled = inputsEnabled && hasImage
        binding.btnRetake.visibility = if (hasImage) View.VISIBLE else View.GONE
        binding.txtPreviewInstruction.visibility = if (hasImage) View.VISIBLE else View.GONE
    }

    private fun showProcessedImage(uri: Uri) {
        processedImageUri = uri
        binding.imagePreview.setImageURI(uri)
        binding.txtProcessedUri.text = uri.toString()
        updateInputControls()
    }

    private fun showToast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val TAG = "AddCardActivity"
        private const val STATE_PROCESSED_IMAGE_URI = "processed_image_uri"
    }
}
