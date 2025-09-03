package com.spacetec.diagnostic.auth

import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.auth.models.RegisterRequest
import com.spacetec.diagnostic.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch
import timber.log.Timber

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        authManager = AuthManager.getInstance(this)

        setupUI()
        setupToolbar()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "" // Title is in the layout
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    private fun setupUI() {
        binding.apply {
            // Set up register button
            btnRegister.setOnClickListener {
                if (cbTerms.isChecked) {
                    performRegistration()
                } else {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Please accept the Terms of Service and Privacy Policy",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            // Set up back to login button
            btnBackToLogin.setOnClickListener {
                finish()
            }

            // Set up password visibility toggles
            btnTogglePassword.setOnClickListener {
                togglePasswordVisibility(etPassword, btnTogglePassword)
            }

            btnToggleConfirmPassword.setOnClickListener {
                togglePasswordVisibility(etConfirmPassword, btnToggleConfirmPassword)
            }

            // Set up password strength indicator
            etPassword.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    showPasswordRequirements()
                }
            }

            // Real-time password validation
            etPassword.addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    validatePasswordStrength(s.toString())
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })

            // Confirm password validation
            etConfirmPassword.addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    validatePasswordMatch()
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })
        }
    }

    private fun performRegistration() {
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val firstName = binding.etFirstName.text.toString().trim()
        val lastName = binding.etLastName.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirmPassword = binding.etConfirmPassword.text.toString()
        val phoneNumber = binding.etPhoneNumber.text.toString().trim().takeIf { it.isNotEmpty() }
        val shopCode = binding.etShopCode.text.toString().trim().takeIf { it.isNotEmpty() }

        // Validate input
        if (!validateInput(username, email, firstName, lastName, password, confirmPassword)) {
            return
        }

        showLoading(true)

        lifecycleScope.launch {
            try {
                val request = RegisterRequest(
                    username = username,
                    email = email,
                    password = password,
                    confirmPassword = confirmPassword,
                    firstName = firstName,
                    lastName = lastName,
                    phoneNumber = phoneNumber,
                    shopCode = shopCode
                )

                val response = authManager.register(request)

                if (response.success) {
                    Toast.makeText(this@RegisterActivity, "Registration successful! Please login.", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    showLoading(false)
                    showError(response.message)
                }
            } catch (e: Exception) {
                showLoading(false)
                showError("Registration failed: ${e.message}")
                Timber.e(e, "Registration error")
            }
        }
    }

    private fun validateInput(
        username: String,
        email: String,
        firstName: String,
        lastName: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        var isValid = true

        // Username validation
        if (username.isEmpty()) {
            binding.etUsername.error = "Username is required"
            isValid = false
        } else if (username.length < 3) {
            binding.etUsername.error = "Username must be at least 3 characters"
            isValid = false
        } else {
            binding.etUsername.error = null
        }

        // Email validation
        if (email.isEmpty()) {
            binding.etEmail.error = "Email is required"
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Please enter a valid email address"
            isValid = false
        } else {
            binding.etEmail.error = null
        }

        // First name validation
        if (firstName.isEmpty()) {
            binding.etFirstName.error = "First name is required"
            isValid = false
        } else {
            binding.etFirstName.error = null
        }

        // Last name validation
        if (lastName.isEmpty()) {
            binding.etLastName.error = "Last name is required"
            isValid = false
        } else {
            binding.etLastName.error = null
        }

        // Password validation
        if (password.isEmpty()) {
            binding.etPassword.error = "Password is required"
            isValid = false
        } else {
            binding.etPassword.error = null
        }

        // Confirm password validation
        if (confirmPassword.isEmpty()) {
            binding.etConfirmPassword.error = "Please confirm your password"
            isValid = false
        } else if (password != confirmPassword) {
            binding.etConfirmPassword.error = "Passwords do not match"
            isValid = false
        } else {
            binding.etConfirmPassword.error = null
        }

        return isValid
    }

    private fun validatePasswordStrength(password: String) {
        val requirements = mutableListOf<String>()

        if (password.length < 8) requirements.add("At least 8 characters")
        if (!password.any { it.isUpperCase() }) requirements.add("One uppercase letter")
        if (!password.any { it.isLowerCase() }) requirements.add("One lowercase letter")
        if (!password.any { it.isDigit() }) requirements.add("One number")
        if (!password.any { !it.isLetterOrDigit() }) requirements.add("One special character")

        binding.apply {
            if (requirements.isEmpty()) {
                tvPasswordStrength.apply {
                    text = "Password strength: Strong"
                    setTextColor(getColor(android.R.color.holo_green_dark))
                    visibility = View.VISIBLE
                }
                layoutPasswordRequirements.visibility = View.GONE
            } else {
                tvPasswordStrength.apply {
                    text = "Password strength: Weak"
                    setTextColor(getColor(android.R.color.holo_red_dark))
                    visibility = View.VISIBLE
                }
                showPasswordRequirements()
            }
        }
    }

    private fun validatePasswordMatch() {
        val password = binding.etPassword.text.toString()
        val confirmPassword = binding.etConfirmPassword.text.toString()

        binding.apply {
            if (confirmPassword.isNotEmpty()) {
                if (password == confirmPassword) {
                    tvPasswordMatch.apply {
                        text = "Passwords match"
                        setTextColor(getColor(android.R.color.holo_green_dark))
                        visibility = View.VISIBLE
                    }
                } else {
                    tvPasswordMatch.apply {
                        text = "Passwords do not match"
                        setTextColor(getColor(android.R.color.holo_red_dark))
                        visibility = View.VISIBLE
                    }
                }
            } else {
                tvPasswordMatch.visibility = View.GONE
            }
        }
    }

    private fun showPasswordRequirements() {
        binding.layoutPasswordRequirements.visibility = View.VISIBLE
    }

    private fun togglePasswordVisibility(editText: android.widget.EditText, button: android.widget.ImageButton) {
        val isVisible = editText.transformationMethod == null
        if (isVisible) {
            editText.transformationMethod = PasswordTransformationMethod.getInstance()
            button.setImageResource(R.drawable.ic_visibility_off)
        } else {
            editText.transformationMethod = null
            button.setImageResource(R.drawable.ic_visibility)
        }
        editText.setSelection(editText.text.length)
    }

    private fun showLoading(show: Boolean) {
        binding.apply {
            progressBar.visibility = if (show) View.VISIBLE else View.GONE
            btnRegister.isEnabled = !show
            btnBackToLogin.isEnabled = !show
            cbTerms.isEnabled = !show
            etFirstName.isEnabled = !show
            etLastName.isEnabled = !show
            etEmail.isEnabled = !show
            etUsername.isEnabled = !show
            etPassword.isEnabled = !show
            etConfirmPassword.isEnabled = !show
            etPhoneNumber.isEnabled = !show
            etShopCode.isEnabled = !show
        }
    }

    private fun showError(message: String) {
        binding.tvError.apply {
            text = message
            visibility = View.VISIBLE
        }

        // Hide error after 5 seconds
        binding.tvError.postDelayed({
            binding.tvError.visibility = View.GONE
        }, 5000)
    }
}
