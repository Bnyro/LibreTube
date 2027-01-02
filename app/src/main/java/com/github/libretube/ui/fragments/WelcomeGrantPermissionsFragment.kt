package com.github.libretube.ui.fragments

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import coil3.toUri
import com.github.libretube.BuildConfig
import com.github.libretube.R
import com.github.libretube.databinding.FragmentGrantPermissionsBinding
import com.github.libretube.databinding.FragmentSynchronizationMethodBinding
import com.github.libretube.ui.models.WelcomeViewModel

private class BatteryOptimizationResultContracts : ActivityResultContract<Unit, Boolean>() {
    override fun createIntent(
        context: Context,
        input: Unit
    ): Intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        setData("package:${BuildConfig.APPLICATION_ID}".toUri())
    }

    override fun parseResult(
        resultCode: Int,
        intent: Intent?
    ): Boolean = resultCode == Activity.RESULT_OK
}

class WelcomeGrantPermissionsFragment : Fragment(R.layout.fragment_grant_permissions) {
    private var _binding: FragmentGrantPermissionsBinding? = null
    private val binding get() = _binding!!

    private val viewModel by activityViewModels<WelcomeViewModel> { WelcomeViewModel.Factory }

    private val requestNotificationsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.setNotificationPermsGranted()
        }
    private val requestDisableBatteryOptimization = registerForActivityResult(
        BatteryOptimizationResultContracts()
    ) { granted ->
        if (granted) viewModel.setBatteryOptimizationDisabled()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentGrantPermissionsBinding.bind(view)

        binding.prev.setOnClickListener { viewModel.restoreProgress() }
        binding.okay.setOnClickListener { viewModel.advanceProgress() }

        binding.grantNotifications.setOnClickListener {
            requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        binding.disableBatteryOptimization.setOnClickListener {
            requestDisableBatteryOptimization.launch(Unit)
        }

        val powerManager = requireContext().getSystemService<PowerManager>()!!
        if (powerManager.isIgnoringBatteryOptimizations(BuildConfig.APPLICATION_ID)) {
            viewModel.setBatteryOptimizationDisabled()
        }

        if (requireContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            viewModel.setNotificationPermsGranted()
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            if (state.notificationPermissionsGranted) {
                binding.grantNotifications.isGone = true
                binding.grantNotificationsCheckmark.isVisible = true
            }

            if (state.batteryOptimizationDisabled) {
                binding.disableBatteryOptimization.isGone = true
                binding.disableBatteryOptimizationCheckmark.isVisible = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}