package com.spacetec.diagnostic.auth

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.MainActivity
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.auth.models.LoginRequest
import com.spacetec.diagnostic.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch
import timber.log.Timber

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        authManager = AuthManager.getInstance(this)

        setupUI()
        observeAuthState()
    }

    private fun setupUI() {
        binding.apply {
            // Set up login button
            btnLogin.setOnClickListener {
                performLogin()
            }

            // Set up register button
            btnRegister.setOnClickListener {
                startActivity(Intent(this@LoginActivity, RegisterActivity::class.java))
            }

            // Set up forgot password
            tvForgotPassword.setOnClickListener {
                showForgotPasswordDialog()
            }

            // Set up password visibility toggle
            btnTogglePassword.setOnClickListener {
                togglePasswordVisibility()
            }

            // Set up demo accounts info
            tvDemoAccounts.setOnClickListener {
                showDemoAccountsInfo()
            }

            // Pre-fill demo credentials for testing
            etUsername.setText("admin")
            etPassword.setText("assdf4321")
        }
    }

    private fun observeAuthState() {
        lifecycleScope.launch {
            authManager.authState.collect { state ->
                when (state) {
                    is AuthState.Authenticated -> {
                        // Navigate to main activity
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        finish()
                    }
                    is AuthState.Loading -> {
                        showLoading(true)
                    }
                    is AuthState.Error -> {
                        showLoading(false)
                        showError(state.message)
                    }
                    is AuthState.Unauthenticated -> {
                        showLoading(false)
                    }
                }
            }
        }
    }

    private fun performLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val rememberMe = binding.cbRememberMe.isChecked

        // Validate input
        if (username.isEmpty()) {
            binding.etUsername.error = "Username is required"
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = "Password is required"
            return
        }

        // Clear previous errors
        binding.etUsername.error = null
        binding.etPassword.error = null

        showLoading(true)

        lifecycleScope.launch {
            try {
                val request = LoginRequest(username, password, rememberMe)
                val response = authManager.login(request)

                if (response.success) {
                    // Success is handled by auth state observer
                    Timber.i("Login successful for user: $username")
                } else {
                    showLoading(false)
                    showError(response.message)
                }
            } catch (e: Exception) {
                showLoading(false)
                showError("Login failed: ${e.message}")
                Timber.e(e, "Login error")
            }
        }
    }

    private fun togglePasswordVisibility() {
        val isVisible = binding.etPassword.transformationMethod == null
        if (isVisible) {
            binding.etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            binding.btnTogglePassword.setImageResource(R.drawable.ic_visibility_off)
        } else {
            binding.etPassword.transformationMethod = null
            binding.btnTogglePassword.setImageResource(R.drawable.ic_visibility)
        }
        binding.etPassword.setSelection(binding.etPassword.text?.length ?: 0)
    }

    private fun showDemoAccountsInfo() {
        val message = """
            Demo Accounts:
            
            Administrator:
            Username: admin
            Password: assdf4321
            
            Technician:
            Username: tech
            Password: password
            
            These are demo accounts for testing purposes.
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Demo Accounts")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showLoading(show: Boolean) {
        binding.apply {
            if (show) {
                progressBar.visibility = View.VISIBLE
                btnLogin.isEnabled = false
                btnRegister.isEnabled = false
            } else {
                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true
                btnRegister.isEnabled = true
            }
        }
    }

    private fun showError(message: String) {
        binding.tvError.apply {
            text = message
            visibility = View.VISIBLE
        }

        // Auto-hide error after 5 seconds
        binding.tvError.postDelayed({
            binding.tvError.visibility = View.GONE
        }, 5000)
    }

    private fun showForgotPasswordDialog() {
        val editText = android.widget.EditText(this).apply {
            hint = "Enter your email address"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage("Enter your email address to receive password reset instructions.")
            .setView(editText)
            .setPositiveButton("Send Reset Email") { _, _ ->
                val email = editText.text.toString().trim()
                if (email.isNotEmpty() && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    // In production, send actual reset email
                    Toast.makeText(this, "Password reset instructions sent to $email", Toast.LENGTH_LONG).show()

                    // Log the action
                    Timber.i("Password reset requested for: $email")
                } else {
                    Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
