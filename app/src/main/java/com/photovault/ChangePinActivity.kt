package com.photovault

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.photovault.databinding.ActivityPinBinding
import java.security.MessageDigest

class ChangePinActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinBinding
    private val prefs by lazy { getSharedPreferences("vault_prefs", MODE_PRIVATE) }

    private enum class Step { VERIFY_CURRENT, ENTER_NEW, CONFIRM_NEW }
    private var step = Step.VERIFY_CURRENT
    private var pendingNewPin = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Change PIN"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        updatePrompt()
        binding.btnConfirm.setOnClickListener { handleConfirm() }
    }

    private fun handleConfirm() {
        val input = binding.etPin.text?.toString()?.trim() ?: ""
        if (input.length < 4) { showError("PIN must be at least 4 digits"); return }

        when (step) {
            Step.VERIFY_CURRENT -> {
                if (hash(input) == prefs.getString("pin_hash", null)) {
                    step = Step.ENTER_NEW
                    updatePrompt()
                    binding.etPin.text?.clear()
                    hideError()
                } else {
                    binding.etPin.text?.clear()
                    showError("Incorrect PIN")
                }
            }
            Step.ENTER_NEW -> {
                pendingNewPin = input
                step = Step.CONFIRM_NEW
                updatePrompt()
                binding.etPin.text?.clear()
                hideError()
            }
            Step.CONFIRM_NEW -> {
                if (input == pendingNewPin) {
                    prefs.edit().putString("pin_hash", hash(input)).apply()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    pendingNewPin = ""
                    step = Step.ENTER_NEW
                    updatePrompt()
                    binding.etPin.text?.clear()
                    showError("PINs didn't match. Try again.")
                }
            }
        }
    }

    private fun updatePrompt() {
        binding.tvTitle.text = when (step) {
            Step.VERIFY_CURRENT -> "Enter current PIN"
            Step.ENTER_NEW      -> "Enter new PIN"
            Step.CONFIRM_NEW    -> "Confirm new PIN"
        }
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }

    private fun hideError() { binding.tvError.visibility = View.INVISIBLE }

    private fun hash(pin: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())
            .joinToString("") { "%02x".format(it) }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
