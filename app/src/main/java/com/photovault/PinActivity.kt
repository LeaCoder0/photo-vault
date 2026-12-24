package com.photovault

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.photovault.databinding.ActivityPinBinding
import java.security.MessageDigest

class PinActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinBinding

    private val prefs by lazy { getSharedPreferences("vault_prefs", MODE_PRIVATE) }
    private val pinKey = "pin_hash"

    private var isSettingPin = false
    private var firstEntry = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isSettingPin = prefs.getString(pinKey, null) == null

        if (isSettingPin) {
            binding.tvTitle.text = "Create a PIN"
        } else {
            binding.tvTitle.text = "Enter PIN"
        }

        binding.btnConfirm.setOnClickListener { handleConfirm() }
    }

    private fun handleConfirm() {
        val input = binding.etPin.text?.toString()?.trim() ?: ""
        if (input.length < 4) {
            showError("PIN must be at least 4 digits")
            return
        }

        if (isSettingPin) {
            handleSetPin(input)
        } else {
            handleVerifyPin(input)
        }
    }

    private fun handleSetPin(input: String) {
        if (firstEntry.isEmpty()) {
            // First entry — ask to confirm
            firstEntry = input
            binding.tvTitle.text = "Confirm PIN"
            binding.etPin.text?.clear()
            hideError()
        } else {
            // Second entry — verify match
            if (input == firstEntry) {
                prefs.edit().putString(pinKey, hash(input)).apply()
                openApp()
            } else {
                firstEntry = ""
                binding.tvTitle.text = "Create a PIN"
                binding.etPin.text?.clear()
                showError("PINs didn't match. Try again.")
            }
        }
    }

    private fun handleVerifyPin(input: String) {
        val stored = prefs.getString(pinKey, null)
        if (stored == hash(input)) {
            openApp()
        } else {
            binding.etPin.text?.clear()
            showError("Incorrect PIN. Try again.")
        }
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        binding.tvError.visibility = View.INVISIBLE
    }

    private fun hash(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    override fun onBackPressed() {
        // Prevent bypassing PIN by pressing back
        finishAffinity()
    }
}
