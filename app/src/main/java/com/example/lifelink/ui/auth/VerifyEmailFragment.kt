package com.example.lifelink.ui.auth

import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentVerifyEmailBinding

class VerifyEmailFragment : Fragment() {

    private var _binding: FragmentVerifyEmailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private var resendTimer: CountDownTimer? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVerifyEmailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val email = viewModel.currentUserEmail.ifEmpty { "your email" }
        binding.tvVerifyMessage.text = getString(R.string.verify_email_body, email)

        binding.btnCheckVerified.setOnClickListener {
            setBusy(true)
            viewModel.refreshVerificationStatus()
        }

        binding.btnResendEmail.setOnClickListener {
            binding.btnResendEmail.isEnabled = false
            viewModel.sendVerificationEmail()
            startResendCooldown()
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            findNavController().navigate(R.id.action_verifyEmailFragment_to_loginFragment)
        }

        viewModel.verificationStatus.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            setBusy(false)
            result.onSuccess { verified ->
                if (verified) {
                    Toast.makeText(requireContext(), R.string.verify_success, Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.action_verifyEmailFragment_to_homeFragment)
                } else {
                    Toast.makeText(requireContext(), R.string.verify_not_yet, Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Error", Toast.LENGTH_LONG).show()
            }
            viewModel.clearVerificationEvents()
        }

        viewModel.verificationEmailSent.observe(viewLifecycleOwner) { result ->
            result ?: return@observe
            result.onSuccess {
                Toast.makeText(requireContext(), R.string.verify_sent, Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Failed to send", Toast.LENGTH_LONG).show()
            }
            viewModel.clearVerificationEvents()
        }
    }

    private fun startResendCooldown() {
        resendTimer?.cancel()
        resendTimer = object : CountDownTimer(30_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                if (_binding == null) return
                val sec = (millisUntilFinished / 1000L).toInt() + 1
                binding.btnResendEmail.isEnabled = false
                binding.btnResendEmail.text = getString(R.string.btn_resend_cooldown, sec)
            }

            override fun onFinish() {
                if (_binding == null) return
                binding.btnResendEmail.isEnabled = true
                binding.btnResendEmail.text = getString(R.string.btn_resend_email)
            }
        }.start()
    }

    private fun setBusy(busy: Boolean) {
        binding.progressBar.visibility = if (busy) View.VISIBLE else View.GONE
        binding.btnCheckVerified.isEnabled = !busy
    }

    override fun onDestroyView() {
        super.onDestroyView()
        resendTimer?.cancel()
        resendTimer = null
        _binding = null
    }
}
