package com.photovault

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.photovault.data.AppDatabase
import com.photovault.data.Category
import com.photovault.data.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class ShareReceiverActivity : AppCompatActivity() {

    private val db by lazy { AppDatabase.getDatabase(this) }
    private val prefs by lazy { getSharedPreferences("vault_prefs", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Transparent window — only dialogs are shown
        setContentView(View(this))

        val uris = resolveUris()
        if (uris.isEmpty()) {
            Toast.makeText(this, "No image found to import", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        showPinDialog(uris)
    }

    private fun resolveUris(): List<Uri> {
        val action = intent.action ?: return emptyList()
        return when {
            action == android.content.Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM)
                }
                listOfNotNull(uri)
            }
            action == android.content.Intent.ACTION_SEND_MULTIPLE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM)
                } ?: emptyList()
            }
            else -> emptyList()
        }
    }

    private fun showPinDialog(uris: List<Uri>) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(InputFilter.LengthFilter(6))
            hint = "Enter your PIN"
        }
        val px = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(px, 8, px, 0)
            addView(input)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Photo Vault")
            .setMessage("Enter PIN to save ${uris.size} photo(s)")
            .setView(container)
            .setPositiveButton("Unlock") { _, _ ->
                val pin = input.text.toString()
                if (hash(pin) == prefs.getString("pin_hash", null)) {
                    showCategoryPicker(uris)
                } else {
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun showCategoryPicker(uris: List<Uri>) {
        lifecycleScope.launch {
            val categories = withContext(Dispatchers.IO) {
                db.categoryDao().getAllCategoriesOnce()
            }
            val labels = categories.map { it.name }.toMutableList<String>()
            labels.add("＋ Create new category")

            MaterialAlertDialogBuilder(this@ShareReceiverActivity)
                .setTitle("Save to category")
                .setItems(labels.toTypedArray()) { _, which ->
                    if (which == categories.size) {
                        showCreateCategoryDialog(uris)
                    } else {
                        saveToCategory(uris, categories[which].id)
                    }
                }
                .setNegativeButton("Cancel") { _, _ -> finish() }
                .show()
        }
    }

    private fun showCreateCategoryDialog(uris: List<Uri>) {
        val input = EditText(this).apply { hint = "Category name" }
        val px = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(px, 8, px, 0)
            addView(input)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("New Category")
            .setView(container)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isEmpty()) { finish(); return@setPositiveButton }
                lifecycleScope.launch {
                    val catId = withContext(Dispatchers.IO) {
                        db.categoryDao().insert(Category(name = name))
                    }
                    saveToCategory(uris, catId)
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .show()
    }

    private fun saveToCategory(uris: List<Uri>, categoryId: Long) {
        lifecycleScope.launch {
            var saved = 0
            withContext(Dispatchers.IO) {
                val photoDir = File(filesDir, "photos").also { it.mkdirs() }
                for (uri in uris) {
                    try {
                        val seq = db.photoDao().getMaxSequence(categoryId) + 1
                        val filename = "${categoryId}_${seq}_${System.currentTimeMillis()}.jpg"
                        val dest = File(photoDir, filename)
                        contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        val takenAt = readExifDate(dest)
                        db.photoDao().insert(
                            Photo(categoryId = categoryId, filename = filename, sequence = seq, takenAt = takenAt)
                        )
                        saved++
                    } catch (_: Exception) { }
                }
            }
            Toast.makeText(this@ShareReceiverActivity,
                "$saved photo(s) saved to vault", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun hash(pin: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
