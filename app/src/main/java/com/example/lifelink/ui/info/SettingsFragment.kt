package com.example.lifelink.ui.info

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.alerts.AlertScheduler
import com.example.lifelink.alerts.NotificationHelper
import com.example.lifelink.databinding.FragmentSettingsBinding
import com.example.lifelink.location.RecentLocationsStore
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.ErrorUtils
import com.example.lifelink.utils.NetworkUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val repository = FirebaseRepository()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val ctx = context ?: return@registerForActivityResult
        if (granted) {
            AlertScheduler.resetDenialCount(ctx)
            AlertScheduler.schedule(ctx)
            setAlertsSwitchSafely(true)
            Toast.makeText(ctx, R.string.alerts_enabled_toast, Toast.LENGTH_SHORT).show()
        } else {
            val denials = AlertScheduler.incrementDenialCount(ctx)
            AlertScheduler.cancel(ctx)
            setAlertsSwitchSafely(false)
            if (denials >= 2) {
                showOpenNotificationSettingsDialog()
            }
        }
    }

    private val alertsListener = CompoundButton.OnCheckedChangeListener { _, isChecked ->
        val ctx = context ?: return@OnCheckedChangeListener
        if (isChecked) {
            handleEnableAlerts(ctx)
        } else {
            AlertScheduler.cancel(ctx)
            Toast.makeText(ctx, R.string.alerts_disabled_toast, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val enabled = AlertScheduler.isAlertsEnabled(requireContext()) &&
                NotificationHelper.hasNotificationPermission(requireContext())
        setAlertsSwitchSafely(enabled)
        updateLanguageLabel()

        binding.cardLanguage.setOnClickListener {
            showLanguageChooserDialog()
        }

        binding.btnDisclaimer.setOnClickListener {
            findNavController().navigate(R.id.action_settingsFragment_to_disclaimerFragment)
        }

        binding.btnLogout.setOnClickListener {
            AlertScheduler.cancel(requireContext())
            repository.logout()
            findNavController().navigate(R.id.action_settingsFragment_to_loginFragment)
        }

        binding.btnDeleteAccount.setOnClickListener {
            showDeleteConfirmationDialog()
        }
    }

    private fun updateLanguageLabel() {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val labelRes = when {
            tags.startsWith("kn") -> R.string.lang_kannada
            tags.startsWith("hi") -> R.string.lang_hindi
            tags.startsWith("te") -> R.string.lang_telugu
            tags.startsWith("ta") -> R.string.lang_tamil
            tags.startsWith("ml") -> R.string.lang_malayalam
            tags.startsWith("mr") -> R.string.lang_marathi
            tags.startsWith("bn") -> R.string.lang_bengali
            tags.startsWith("gu") -> R.string.lang_gujarati
            tags.startsWith("en") -> R.string.lang_english
            else -> R.string.lang_system
        }
        _binding?.tvCurrentLanguage?.text = getString(labelRes)
    }

    private fun showLanguageChooserDialog() {
        val ctx = context ?: return
        val labels = arrayOf(
            getString(R.string.lang_system),
            getString(R.string.lang_english),
            getString(R.string.lang_kannada),
            getString(R.string.lang_hindi),
            getString(R.string.lang_telugu),
            getString(R.string.lang_tamil),
            getString(R.string.lang_malayalam),
            getString(R.string.lang_marathi),
            getString(R.string.lang_bengali),
            getString(R.string.lang_gujarati)
        )
        val tags = arrayOf("", "en", "kn", "hi", "te", "ta", "ml", "mr", "bn", "gu")
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val checked = tags.indexOfFirst { it.isNotEmpty() && currentTags.startsWith(it) }
            .let { if (it >= 0) it else 0 }

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.settings_language_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                val locales = if (tags[which].isEmpty()) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(tags[which])
                }
                AppCompatDelegate.setApplicationLocales(locales)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setAlertsSwitchSafely(checked: Boolean) {
        _binding?.switchNearbyAlerts?.apply {
            setOnCheckedChangeListener(null)
            isChecked = checked
            setOnCheckedChangeListener(alertsListener)
        }
    }

    private fun handleEnableAlerts(ctx: android.content.Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            NotificationHelper.hasNotificationPermission(ctx)
        ) {
            AlertScheduler.schedule(ctx)
            Toast.makeText(ctx, R.string.alerts_enabled_toast, Toast.LENGTH_SHORT).show()
            return
        }

        when {
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                MaterialAlertDialogBuilder(ctx)
                    .setTitle(R.string.alerts_permission_rationale_title)
                    .setMessage(R.string.alerts_permission_rationale_body)
                    .setPositiveButton(R.string.ok) { _, _ ->
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .setNegativeButton(R.string.cancel) { _, _ ->
                        setAlertsSwitchSafely(false)
                    }
                    .setOnCancelListener { setAlertsSwitchSafely(false) }
                    .show()
            }
            AlertScheduler.getDenialCount(ctx) >= 2 -> {
                setAlertsSwitchSafely(false)
                showOpenNotificationSettingsDialog()
            }
            else -> {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun showOpenNotificationSettingsDialog() {
        val ctx = context ?: return
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.alerts_permission_rationale_title)
            .setMessage(R.string.alerts_permission_settings_body)
            .setPositiveButton(R.string.alerts_open_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", ctx.packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDeleteConfirmationDialog() {
        val ctx = context ?: return
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.delete_account_title)
            .setMessage(R.string.delete_account_confirm_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete_account_btn_confirm) { _, _ ->
                showPasswordPromptDialog()
            }
            .show()
    }

    private fun showPasswordPromptDialog() {
        val ctx = context ?: return
        val input = EditText(ctx).apply {
            hint = getString(R.string.delete_account_password_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val container = FrameLayout(ctx).apply {
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.delete_account_title)
            .setView(container)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete_account_btn_confirm) { _, _ ->
                val password = input.text.toString()
                if (password.isBlank()) {
                    Toast.makeText(
                        ctx,
                        getString(R.string.delete_account_password_required),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    performAccountDeletion(password)
                }
            }
            .show()
    }

    private fun performAccountDeletion(password: String) {
        if (!NetworkUtils.isOnline(requireContext())) {
            Toast.makeText(
                requireContext(),
                getString(R.string.error_no_internet_action),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        setBusy(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val result = repository.deleteAccount(password)
            if (_binding == null || !isAdded) return@launch
            setBusy(false)

            if (result.isSuccess) {
                context?.let {
                    RecentLocationsStore.clear(it)
                    AlertScheduler.cancel(it)
                }
                Toast.makeText(
                    requireContext(),
                    getString(R.string.delete_account_success),
                    Toast.LENGTH_SHORT
                ).show()
                findNavController().navigate(R.id.action_settingsFragment_to_loginFragment)
            } else {
                val msg = ErrorUtils.friendlyMessage(result.exceptionOrNull())
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        _binding?.apply {
            progressBar.visibility = if (busy) View.VISIBLE else View.GONE
            btnDeleteAccount.isEnabled = !busy
            btnLogout.isEnabled = !busy
            btnDisclaimer.isEnabled = !busy
            switchNearbyAlerts.isEnabled = !busy
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
