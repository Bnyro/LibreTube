package com.github.libretube.ui.activities

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.os.bundleOf
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import androidx.navigation.fragment.NavHostFragment
import com.github.libretube.R
import com.github.libretube.constants.IntentData
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.databinding.ActivityWelcomeBinding
import com.github.libretube.enums.SyncServerType
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.repo.UserDataRepositoryHelper
import com.github.libretube.ui.base.BaseActivity
import com.github.libretube.ui.dialogs.LoginDialog
import com.github.libretube.ui.dialogs.SelectInstanceDialog
import com.github.libretube.ui.fragments.WelcomeGrantPermissionsFragment
import com.github.libretube.ui.fragments.WelcomeSynchronizationMethodFragment
import com.github.libretube.ui.models.WelcomeActivityProgress
import com.github.libretube.ui.models.WelcomeViewModel
import com.github.libretube.ui.preferences.BackupRestoreSettings
import com.github.libretube.ui.preferences.DataManagementSettings.Companion.INSTANCE_DIALOG_REQUEST_KEY

class WelcomeActivity : BaseActivity() {
    private val viewModel by viewModels<WelcomeViewModel> { WelcomeViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = binding.fragmentContainer.getFragment<NavHostFragment>()
        viewModel.uiState.observe(this) { state ->
            when (state.currentProgress) {
                WelcomeActivityProgress.ChooseSynchronizationMethod -> {
                    if (navHost.childFragmentManager.fragments.filterIsInstance<WelcomeSynchronizationMethodFragment>().isEmpty()) {
                        navHost.childFragmentManager.commit {
                            replace<WelcomeSynchronizationMethodFragment>(binding.fragmentContainer.id)
                        }
                    }
                }
                WelcomeActivityProgress.GrantPermissions -> {
                    if (navHost.childFragmentManager.fragments.filterIsInstance<WelcomeGrantPermissionsFragment>().isEmpty()) {
                        navHost.childFragmentManager.commit {
                            replace<WelcomeGrantPermissionsFragment>(binding.fragmentContainer.id)
                        }
                    }
                }
                WelcomeActivityProgress.Finished -> {
                    PreferenceHelper.putBoolean(PreferenceKeys.WELCOME_ACTIVITY_FINISHED, true)

                    val mainActivityIntent = Intent(this, MainActivity::class.java)
                    startActivity(mainActivityIntent)
                    finish()
                    viewModel.advanceProgress()
                }
            }
        }
    }

    override fun requestOrientationChange() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
    }
}