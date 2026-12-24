package com.photovault

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.photovault.data.Category
import com.photovault.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: CategoryViewModel by viewModels()
    private lateinit var adapter: CategoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        adapter = CategoryAdapter(
            onClick = { cat -> openCategory(cat) },
            onLongClick = { cat -> showCategoryOptions(cat) }
        )

        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = adapter

        lifecycleScope.launch {
            vm.categoriesWithCount.collect { adapter.submitList(it) }
        }

        binding.fab.setOnClickListener { showAddDialog() }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_change_pin -> {
                startActivity(Intent(this, ChangePinActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun openCategory(cat: Category) {
        startActivity(Intent(this, CategoryActivity::class.java).apply {
            putExtra(CategoryActivity.EXTRA_CATEGORY_ID, cat.id)
            putExtra(CategoryActivity.EXTRA_CATEGORY_NAME, cat.name)
        })
    }

    private fun dialogInput(hint: String, prefill: String = ""): Pair<FrameLayout, EditText> {
        val input = EditText(this).apply {
            this.hint = hint
            if (prefill.isNotEmpty()) setText(prefill)
        }
        val px = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(px, 0, px, 0)
            addView(input)
        }
        return container to input
    }

    private fun showAddDialog() {
        val (container, input) = dialogInput("Category name")
        MaterialAlertDialogBuilder(this)
            .setTitle("New Category")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) vm.addCategory(name)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCategoryOptions(cat: Category) {
        MaterialAlertDialogBuilder(this)
            .setTitle(cat.name)
            .setItems(arrayOf("Rename", "Delete")) { _, which ->
                when (which) {
                    0 -> showRenameDialog(cat)
                    1 -> confirmDelete(cat)
                }
            }
            .show()
    }

    private fun showRenameDialog(cat: Category) {
        val (container, input) = dialogInput("Category name", cat.name)
        MaterialAlertDialogBuilder(this)
            .setTitle("Rename")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) vm.renameCategory(cat, name)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(cat: Category) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete \"${cat.name}\"?")
            .setMessage("All photos in this category will be deleted.")
            .setPositiveButton("Delete") { _, _ -> vm.deleteCategory(cat) }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
