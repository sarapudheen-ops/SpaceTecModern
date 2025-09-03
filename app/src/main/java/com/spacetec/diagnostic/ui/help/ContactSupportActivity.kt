package com.spacetec.diagnostic.ui.help

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityContactSupportBinding
import java.util.*

class ContactSupportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactSupportBinding
    private val supportEmail = "support@spacetec.com"
    private val supportPhone = "+18001234567"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactSupportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupClickListeners()
        updateOnlineStatus()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupClickListeners() {
        binding.emailSupportCard.setOnClickListener {
            openEmailSupport()
        }

        binding.phoneSupportCard.setOnClickListener {
            callPhoneSupport()
        }

        binding.liveChatCard.setOnClickListener {
            openLiveChat()
        }

        binding.btnSendMessage.setOnClickListener {
            sendSupportMessage()
        }
    }

    private fun updateOnlineStatus() {
        val isOnline = isSupportOnline()
        binding.onlineStatus.text = if (isOnline) "Online now" else "Offline"
        binding.onlineIndicator.backgroundTintList = ContextCompat.getColorStateList(
            this,
            if (isOnline) R.color.success else R.color.error
        )
    }

    private fun isSupportOnline(): Boolean {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        // Monday to Friday, 9 AM to 6 PM EST
        return dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY && hour in 9..17
    }

    private fun openEmailSupport() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$supportEmail")
            putExtra(Intent.EXTRA_SUBJECT, "SpaceTec Support Request")
            putExtra(Intent.EXTRA_TEXT, generateEmailTemplate())
        }

        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generateEmailTemplate(): String {
        return buildString {
            appendLine("Dear SpaceTec Support,")
            appendLine()
            appendLine("[Please describe your issue here]")
            appendLine()
            appendLine("---")
            appendLine("App Version: ${getAppVersion()}")
            appendLine("Device: ${android.os.Build.MODEL}")
            appendLine("Android Version: ${android.os.Build.VERSION.RELEASE}")
        }
    }

    private fun getAppVersion(): String {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun callPhoneSupport() {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$supportPhone")
        }

        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "Unable to make phone call", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openLiveChat() {
        if (!isSupportOnline()) {
            Toast.makeText(this, "Live chat is currently offline. Please try during business hours.", Toast.LENGTH_LONG).show()
            return
        }

        // In a real app, this would open a chat SDK or WebView
        Toast.makeText(this, "Opening live chat...", Toast.LENGTH_SHORT).show()

        // Example: Open web-based chat
        val chatUrl = "https://support.spacetec.com/chat"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(chatUrl))
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        }
    }

    private fun sendSupportMessage() {
        val subject = binding.subjectEditText.text?.toString()?.trim() ?: ""
        val message = binding.messageEditText.text?.toString()?.trim() ?: ""

        when {
            subject.isEmpty() -> {
                binding.subjectEditText.error = "Subject is required"
                binding.subjectEditText.requestFocus()
            }
            message.isEmpty() -> {
                binding.messageEditText.error = "Message is required"
                binding.messageEditText.requestFocus()
            }
            message.length < 10 -> {
                binding.messageEditText.error = "Please provide more details"
                binding.messageEditText.requestFocus()
            }
            else -> {
                submitSupportRequest(subject, message)
            }
        }
    }

    private fun submitSupportRequest(subject: String, message: String) {
        // Show loading state
        binding.btnSendMessage.isEnabled = false
        binding.btnSendMessage.text = "Sending..."

        // In a real app, this would send to a backend API
        // Simulating network request
        binding.root.postDelayed({
            // Reset button state
            binding.btnSendMessage.isEnabled = true
            binding.btnSendMessage.text = "Send Message"

            // Clear form
            binding.subjectEditText.text?.clear()
            binding.messageEditText.text?.clear()

            // Show success message
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Message Sent")
                .setMessage("Thank you for contacting us. We'll respond within 24 hours.")
                .setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                    finish() // Go back to previous screen
                }
                .show()
        }, 2000)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
