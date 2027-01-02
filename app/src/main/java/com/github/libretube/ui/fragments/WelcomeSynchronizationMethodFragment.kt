package com.github.libretube.ui.fragments

import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.github.libretube.R
import com.github.libretube.constants.IntentData
import com.github.libretube.constants.PreferenceKeys
import com.github.libretube.databinding.FragmentSynchronizationMethodBinding
import com.github.libretube.enums.SyncServerType
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.repo.UserDataRepositoryHelper
import com.github.libretube.ui.dialogs.LoginDialog
import com.github.libretube.ui.dialogs.SelectInstanceDialog
import com.github.libretube.ui.models.WelcomeViewModel
import com.github.libretube.ui.preferences.BackupRestoreSettings
import com.github.libretube.ui.preferences.DataManagementSettings.Companion.INSTANCE_DIALOG_REQUEST_KEY

class WelcomeSynchronizationMethodFragment: Fragment(R.layout.fragment_synchronization_method) {
    private var _binding: FragmentSynchronizationMethodBinding? = null
    private val binding get() = _binding!!

    private val viewModel by activityViewModels<WelcomeViewModel> { WelcomeViewModel.Factory }

    private val restoreFilePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            viewModel.restoreAdvancedBackup(requireContext(), uri)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSynchronizationMethodBinding.bind(view)

        binding.restore.setOnClickListener {
            restoreFilePicker.launch(BackupRestoreSettings.JSON)
        }

        binding.okay.setOnClickListener {
            viewModel.advanceProgress()
        }

        childFragmentManager.setFragmentResultListener(
            INSTANCE_DIALOG_REQUEST_KEY,
            this
        ) { _, bundle ->
            val loggedIn = bundle.getBoolean(IntentData.loginTask)
            if (loggedIn) viewModel.setLoggedIn(true)
        }
        binding.login.setOnClickListener {
            LoginDialog().show(childFragmentManager, null)
        }

        childFragmentManager.setFragmentResultListener(
            SelectInstanceDialog.SELECT_INSTANCE_RESULT_KEY,
            this
        ) { _, bundle ->
            val apiUrl =
                bundle.getString(SelectInstanceDialog.SELECT_INSTANCE_CURRENT_INSTANCE_API_URL_EXTRA)
            if (apiUrl != null) {
                PreferenceHelper.setToken("")
                PreferenceHelper.putString(PreferenceKeys.AUTH_INSTANCE, apiUrl)
                viewModel.setPipedInstance(apiUrl)
            }
        }
        binding.selectInstance.setOnClickListener {
            SelectInstanceDialog()
                .apply {
                    val selectedInstance = this@WelcomeSynchronizationMethodFragment.viewModel.uiState.value?.selectedPipedInstance
                    arguments = bundleOf(
                        SelectInstanceDialog.SELECT_INSTANCE_TITLE_EXTRA to this@WelcomeSynchronizationMethodFragment.getString(R.string.auth_instance),
                        SelectInstanceDialog.SELECT_INSTANCE_CURRENT_INSTANCE_API_URL_EXTRA to selectedInstance
                    )
                }
                .show(childFragmentManager, null)
        }

        binding.syncTypeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val index = binding.syncTypeGroup.children.indexOfFirst { it.id == checkedId }
                val syncServerType = SyncServerType.entries[index]
                viewModel.setSyncServerType(syncServerType)
            }
        }

        // HACK: check if user already used app before by checking if they already loaded the subscriptions feed
        val userAlreadyUsedAppBefore = PreferenceHelper.getLastCheckedFeedTime(false) != 0L

        viewModel.uiState.observe(viewLifecycleOwner) { (_, syncServerType, loggedIn, pipedInstance) ->
            binding.okay.isEnabled = syncServerType == SyncServerType.NONE || loggedIn

            binding.selectInstance.isVisible = syncServerType == SyncServerType.PIPED
            binding.login.isVisible = syncServerType != SyncServerType.NONE
            binding.login.isEnabled =
                syncServerType == SyncServerType.LIBRETUBE || (syncServerType == SyncServerType.PIPED && pipedInstance != null)

            binding.switchSyncTypeWarning.isVisible = syncServerType != SyncServerType.NONE && userAlreadyUsedAppBefore

            binding.infoText.text = when (syncServerType) {
                SyncServerType.NONE -> getString(R.string.sync_type_summary_none)
                SyncServerType.LIBRETUBE -> getString(
                    R.string.sync_type_summary_libretube,
                    "https://github.com/libre-tube/sync-server"
                )

                SyncServerType.PIPED -> getString(
                    R.string.sync_type_summary_piped,
                    "https://github.com/TeamPiped/piped"
                )
            }
        }

        // set initially displayed option from settings
        val selected = UserDataRepositoryHelper.syncServerType
        binding.syncTypeGroup.check(binding.syncTypeGroup.children.toList()[selected.ordinal].id)
        // trigger initial change of sync server so that the info text is updated (see above)
        viewModel.setSyncServerType(selected)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}