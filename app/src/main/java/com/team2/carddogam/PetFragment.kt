package com.team2.carddogam

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.google.android.material.snackbar.Snackbar
import com.team2.carddogam.databinding.FragmentPetBinding
import com.team2.carddogam.pet.PetBalance
import com.team2.carddogam.pet.PetController
import com.team2.carddogam.pet.PetCore
import com.team2.carddogam.pet.PetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PetFragment : Fragment() {
    private var _binding: FragmentPetBinding? = null
    private val binding get() = _binding

    private val petController: PetController = PetCore
    private var isLaunchingPermission = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isLaunchingPermission = false
        val ctx = context ?: return@registerForActivityResult
        val b = binding ?: return@registerForActivityResult

        val prefs = ctx.getSharedPreferences(PREF_PET, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_PERMISSION_REQUESTED, true) }

        if (isGranted) {
            b.cardPermission.visibility = View.GONE
        } else {
            b.cardPermission.visibility = View.VISIBLE
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val b = FragmentPetBinding.inflate(inflater, container, false)
        _binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return

        b.btnGoToCollection.setOnClickListener {
            val act = activity as? MainActivity ?: return@setOnClickListener
            act.showTab(MainContract.TAB_COLLECTION, null)
        }

        b.imgPetArtwork.setOnClickListener {
            try {
                petController.onFeed()
                it.animate().scaleX(1.1f).scaleY(1.1f).setDuration(100).withEndAction {
                    it.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()
                }.start()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to feed pet", e)
            }
        }

        b.btnGrantPermission.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (shouldShowRequestPermissionRationale(Manifest.permission.ACTIVITY_RECOGNITION)) {
                    if (!isLaunchingPermission) {
                        isLaunchingPermission = true
                        permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                    }
                } else {
                    val prefs = ctx.getSharedPreferences(PREF_PET, Context.MODE_PRIVATE)
                    val requestedBefore = prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)
                    if (requestedBefore) {
                        try {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = "package:${ctx.packageName}".toUri()
                            }
                            startActivity(intent)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to open settings", e)
                        }
                    } else {
                        prefs.edit { putBoolean(KEY_PERMISSION_REQUESTED, true) }
                        if (!isLaunchingPermission) {
                            isLaunchingPermission = true
                            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                }
            }
        }

        // Refresh pet state
        try {
            petController.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh pet", e)
        }

        // Collect state in a separate coroutine scope
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    petController.state.collectLatest { state ->
                        updateUi(state)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Error collecting pet state", e)
                }
            }
        }

        // Collect level-ups in a separate coroutine scope
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    petController.levelUps.collectLatest { level ->
                        val v = view ?: return@collectLatest
                        Snackbar.make(v, getString(R.string.pet_level_up_message, level), Snackbar.LENGTH_LONG).show()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Error collecting level ups", e)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activity?.title = getString(R.string.nav_pet)
        checkActivityRecognitionPermission()
    }

    private fun checkActivityRecognitionPermission() {
        val ctx = context ?: return
        val b = binding ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                b.cardPermission.visibility = View.GONE
            } else {
                val prefs = ctx.getSharedPreferences(PREF_PET, Context.MODE_PRIVATE)
                val requestedBefore = prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)

                if (!requestedBefore && !isLaunchingPermission) {
                    prefs.edit { putBoolean(KEY_PERMISSION_REQUESTED, true) }
                    isLaunchingPermission = true
                    permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                } else {
                    b.cardPermission.visibility = View.VISIBLE
                }
            }
        } else {
            b.cardPermission.visibility = View.GONE
        }
    }

    private fun updateUi(state: PetState?) {
        val b = binding ?: return
        if (state == null) {
            b.layoutEmptyState.visibility = View.VISIBLE
            b.layoutNormalState.visibility = View.GONE
            return
        }

        b.layoutEmptyState.visibility = View.GONE
        b.layoutNormalState.visibility = View.VISIBLE

        // Artwork
        b.imgPetArtwork.load(state.artworkUrl) {
            crossfade(true)
            fallback(R.drawable.ic_nav_pet)
            error(R.drawable.ic_nav_pet)
        }

        // Name & Level
        val displayName = state.name ?: getString(R.string.pet_default_name, state.pokemonId)
        b.txtPetName.text = displayName
        b.txtPetLevel.text = getString(R.string.pet_level_format, state.level)

        // XP Progress
        val xpInLevel = state.xpInLevel
        b.txtXpProgress.text = getString(R.string.pet_xp_format, xpInLevel, PetBalance.XP_PER_LEVEL)
        b.progressXp.max = PetBalance.XP_PER_LEVEL
        b.progressXp.setProgressCompat(xpInLevel, true)

        // Happiness
        b.txtHappinessValue.text = getString(R.string.pet_stat_format, state.happiness.toInt(), PetBalance.MAX_STAT.toInt())
        b.progressHappiness.max = PetBalance.MAX_STAT.toInt()
        b.progressHappiness.setProgressCompat(state.happiness.toInt(), true)

        // Fullness
        b.txtFullnessValue.text = getString(R.string.pet_stat_format, state.fullness.toInt(), PetBalance.MAX_STAT.toInt())
        b.progressFullness.max = PetBalance.MAX_STAT.toInt()
        b.progressFullness.setProgressCompat(state.fullness.toInt(), true)

        // Total steps
        b.txtTotalSteps.text = getString(R.string.pet_steps_format, state.totalSteps)

        // Bonus Badge
        if (state.hasBonus) {
            b.chipBonus.visibility = View.VISIBLE
        } else {
            b.chipBonus.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "PetFragment"
        private const val PREF_PET = "pet_prefs"
        private const val KEY_PERMISSION_REQUESTED = "permission_requested"
    }
}
