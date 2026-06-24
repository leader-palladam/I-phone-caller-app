package com.iphonecaller.app.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.iphonecaller.app.databinding.FragmentSettingsBinding
import com.iphonecaller.app.util.PermissionManager
import com.iphonecaller.app.util.PrefsManager

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: PrefsManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PrefsManager(requireContext())
        loadSettings()
        setupListeners()
        updateDialerStatus()
    }

    private fun loadSettings() {
        binding.switchSilenceUnknown.isChecked = prefs.silenceUnknownCallers
        binding.switchAnnounceCaller.isChecked = prefs.announceCaller
        binding.switchAnnounceBluetooth.isChecked = prefs.announceOnBluetooth
        binding.switchAnnounceWired.isChecked = prefs.announceOnWiredHeadset
        binding.switchFadeIn.isChecked = prefs.ringtoneFadeIn
        binding.switchCallRecording.isChecked = prefs.callRecording
        binding.switchAutoRecord.isChecked = prefs.autoRecordUnknown
        binding.switchSpamDetection.isChecked = prefs.spamDetection
        binding.switchFlashOnCall.isChecked = prefs.flashOnCall
        binding.switchVibrate.isChecked = prefs.vibrateDuringCall

        // Show/hide sub-settings
        binding.layoutAnnounceOptions.visibility =
            if (prefs.announceCaller) View.VISIBLE else View.GONE
        binding.layoutAutoRecord.visibility =
            if (prefs.callRecording) View.VISIBLE else View.GONE
    }

    private fun setupListeners() {
        binding.switchSilenceUnknown.setOnCheckedChangeListener { _, checked ->
            prefs.silenceUnknownCallers = checked
        }

        binding.switchAnnounceCaller.setOnCheckedChangeListener { _, checked ->
            prefs.announceCaller = checked
            binding.layoutAnnounceOptions.visibility = if (checked) View.VISIBLE else View.GONE
        }

        binding.switchAnnounceBluetooth.setOnCheckedChangeListener { _, checked ->
            prefs.announceOnBluetooth = checked
        }

        binding.switchAnnounceWired.setOnCheckedChangeListener { _, checked ->
            prefs.announceOnWiredHeadset = checked
        }

        binding.switchFadeIn.setOnCheckedChangeListener { _, checked ->
            prefs.ringtoneFadeIn = checked
        }

        binding.switchCallRecording.setOnCheckedChangeListener { _, checked ->
            prefs.callRecording = checked
            binding.layoutAutoRecord.visibility = if (checked) View.VISIBLE else View.GONE
        }

        binding.switchAutoRecord.setOnCheckedChangeListener { _, checked ->
            prefs.autoRecordUnknown = checked
        }

        binding.switchSpamDetection.setOnCheckedChangeListener { _, checked ->
            prefs.spamDetection = checked
        }

        binding.switchFlashOnCall.setOnCheckedChangeListener { _, checked ->
            prefs.flashOnCall = checked
        }

        binding.switchVibrate.setOnCheckedChangeListener { _, checked ->
            prefs.vibrateDuringCall = checked
        }

        binding.btnSetDefaultDialer.setOnClickListener {
            startActivity(PermissionManager.requestDefaultDialerIntent(requireActivity()))
        }

        binding.btnSetScreeningRole.setOnClickListener {
            PermissionManager.requestCallScreeningIntent(requireActivity())?.let {
                startActivity(it)
            }
        }
    }

    private fun updateDialerStatus() {
        val isDefault = PermissionManager.isDefaultDialer(requireContext())
        binding.tvDialerStatus.text = if (isDefault) "Default Dialer: Active ✓" else "Default Dialer: Not Set"
        binding.tvDialerStatus.setTextColor(
            if (isDefault) android.graphics.Color.GREEN else android.graphics.Color.YELLOW
        )

        val hasScreening = PermissionManager.hasCallScreeningRole(requireContext())
        binding.tvScreeningStatus.text = if (hasScreening) "Call Screening: Active ✓" else "Call Screening: Not Set"
        binding.tvScreeningStatus.setTextColor(
            if (hasScreening) android.graphics.Color.GREEN else android.graphics.Color.YELLOW
        )
    }

    override fun onResume() {
        super.onResume()
        updateDialerStatus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
