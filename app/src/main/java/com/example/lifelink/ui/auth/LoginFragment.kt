package com.example.lifelink.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.lifelink.R
import com.example.lifelink.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Persistent login check: if already logged in, route to Home or VerifyEmail
        if (viewModel.isUserLoggedIn()) {
            if (viewModel.isEmailVerified()) {
                findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
            } else {
                findNavController().navigate(R.id.action_loginFragment_to_verifyEmailFragment)
            }
            return
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnLogin.isEnabled = false
            binding.btnLogin.text = "Logging in..."
            viewModel.login(email, password)
        }

        binding.tvForgotPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(
                    requireContext(),
                    "Please enter your registered email address to reset password",
                    Toast.LENGTH_SHORT
                ).show()
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }
            Toast.makeText(requireContext(), "Sending reset email...", Toast.LENGTH_SHORT).show()
            viewModel.sendPasswordReset(email)
        }

        binding.tvRegister.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_registerFragment)
        }

        // Observe login result
        viewModel.authState.observe(viewLifecycleOwner) { result ->
            binding.btnLogin.isEnabled = true
            binding.btnLogin.text = "Login"

            result.onSuccess {
                Toast.makeText(requireContext(), "Login successful!", Toast.LENGTH_SHORT).show()
                if (viewModel.isEmailVerified()) {
                    findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
                } else {
                    findNavController().navigate(R.id.action_loginFragment_to_verifyEmailFragment)
                }
            }.onFailure { error ->
                Toast.makeText(requireContext(), error.message ?: "Login failed", Toast.LENGTH_LONG).show()
            }
        }

        // Observe password reset result
        viewModel.passwordResetState.observe(viewLifecycleOwner) { result ->
            result.onSuccess {
                Toast.makeText(
                    requireContext(),
                    "Password reset link sent! Check your inbox.",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { error ->
                Toast.makeText(
                    requireContext(),
                    error.message ?: "Failed to send reset email",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
