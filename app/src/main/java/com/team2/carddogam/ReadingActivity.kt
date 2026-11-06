package com.team2.carddogam

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.team2.carddogam.databinding.ActivityReadingBinding

class ReadingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReadingBinding
    private var imageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReadingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Note: ReadingContract.EXTRA_CATEGORY does not exist in ReadingContract yet,
        // so category reading was skipped as instructed without editing ReadingContract.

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
        binding.progressBar.visibility = View.GONE
        binding.txtStatus.text = getString(R.string.image_loaded_ready)
        Log.d(TAG, "ReadingActivity started with image Uri: $imageUri")
    }

    companion object {
        private const val TAG = "ReadingActivity"
    }
}
