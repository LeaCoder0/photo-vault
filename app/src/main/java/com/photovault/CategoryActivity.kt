package com.photovault

import android.content.ContentValues
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.photovault.data.Photo
import com.photovault.databinding.ActivityCategoryBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class CategoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoryBinding
    private val vm: PhotoViewModel by viewModels()
    private lateinit var adapter: PhotoAdapter
    private var categoryId = 0L
    private var actionMode: ActionMode? = null
    private var lastDragId = -1L

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) importFromUris(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        categoryId = intent.getLongExtra(EXTRA_CATEGORY_ID, 0L)
        val categoryName = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: "Category"

        supportActionBar?.title = categoryName
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        adapter = PhotoAdapter(
            onClick = { _, position -> openPhotoViewer(position) },
            onLongClick = { _ -> startSelectionActionMode() },
            onSelectionChanged = { count ->
                if (count == 0 && adapter.selectionMode) {
                    actionMode?.finish()
                } else {
                    actionMode?.title = "$count selected"
                }
            }
        )

        binding.recycler.layoutManager = GridLayoutManager(this, 2)
        binding.recycler.adapter = adapter
        binding.recycler.addOnItemTouchListener(dragSelectTouchListener)

        lifecycleScope.launch {
            vm.getPhotos(categoryId).collect { adapter.submitList(it) }
        }

        binding.fab.setOnClickListener {
            startActivity(Intent(this, CameraActivity::class.java).apply {
                putExtra(CameraActivity.EXTRA_CATEGORY_ID, categoryId)
            })
        }
    }

    private val dragSelectTouchListener = object : RecyclerView.OnItemTouchListener {
        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            return when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> adapter.selectionMode
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    lastDragId = -1L; false
                }
                else -> false
            }
        }

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val child = rv.findChildViewUnder(e.x, e.y) ?: return
                    val position = rv.getChildAdapterPosition(child)
                    if (position == RecyclerView.NO_POSITION) return
                    val photo = adapter.currentList.getOrNull(position) ?: return
                    if (photo.id != lastDragId) {
                        lastDragId = photo.id
                        adapter.selectItem(photo.id, position)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> lastDragId = -1L
            }
        }

        override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {}
    }

    private fun startSelectionActionMode() {
        if (actionMode != null) return
        actionMode = startActionMode(object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                mode.menuInflater.inflate(R.menu.menu_photo_selection, menu)
                return true
            }
            override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                return when (item.itemId) {
                    R.id.action_select_all -> { adapter.selectAll(); mode.title = "${adapter.selectedCount} selected"; true }
                    R.id.action_export -> { exportSelected(); true }
                    R.id.action_delete_selected -> { confirmDeleteSelected(); true }
                    else -> false
                }
            }
            override fun onDestroyActionMode(mode: ActionMode?) {
                adapter.clearSelection()
                actionMode = null
            }
        })
        actionMode?.title = "1 selected"
    }

    private fun exportSelected() {
        val photos = adapter.getSelectedPhotos()
        if (photos.isEmpty()) return
        lifecycleScope.launch {
            var count = 0
            withContext(Dispatchers.IO) {
                val photoDir = File(filesDir, "photos")
                for (photo in photos) {
                    try {
                        val src = File(photoDir, photo.filename)
                        if (!src.exists()) continue
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val values = ContentValues().apply {
                                put(MediaStore.Images.Media.DISPLAY_NAME, photo.filename)
                                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                put(MediaStore.Images.Media.RELATIVE_PATH,
                                    Environment.DIRECTORY_PICTURES + "/PhotoVault")
                            }
                            val uri = contentResolver.insert(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            uri?.let {
                                contentResolver.openOutputStream(it)?.use { out ->
                                    src.inputStream().use { src -> src.copyTo(out) }
                                }
                                count++
                            }
                        } else {
                            val destDir = File(
                                Environment.getExternalStoragePublicDirectory(
                                    Environment.DIRECTORY_PICTURES), "PhotoVault")
                            destDir.mkdirs()
                            val dest = File(destDir, photo.filename)
                            src.copyTo(dest, overwrite = true)
                            MediaScannerConnection.scanFile(
                                applicationContext, arrayOf(dest.absolutePath), null, null)
                            count++
                        }
                    } catch (_: Exception) { }
                }
            }
            Toast.makeText(this@CategoryActivity,
                "$count photo(s) copied to Gallery/PhotoVault", Toast.LENGTH_SHORT).show()
            actionMode?.finish()
        }
    }

    private fun confirmDeleteSelected() {
        val photos = adapter.getSelectedPhotos()
        if (photos.isEmpty()) return
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete ${photos.size} photo(s)?")
            .setMessage("This cannot be undone.")
            .setPositiveButton("Delete") { _, _ -> deletePhotos(photos) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deletePhotos(photos: List<Photo>) {
        val photoDir = File(filesDir, "photos")
        photos.forEach { photo ->
            vm.deletePhoto(photo) {
                File(photoDir, photo.filename).delete()
            }
        }
        actionMode?.finish()
    }

    private fun openPhotoViewer(position: Int) {
        startActivity(Intent(this, PhotoViewActivity::class.java).apply {
            putExtra(PhotoViewActivity.EXTRA_CATEGORY_ID, categoryId)
            putExtra(PhotoViewActivity.EXTRA_START_POSITION, position)
        })
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_category, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_import -> { pickImage.launch("image/*"); true }
            R.id.action_sort -> { showSortDialog(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showSortDialog() {
        val orders = SortOrder.values()
        val labels = orders.map { it.label }.toTypedArray()
        val current = orders.indexOf(vm.sortOrder.value)
        MaterialAlertDialogBuilder(this)
            .setTitle("Sort photos by")
            .setSingleChoiceItems(labels, current) { dialog, which ->
                vm.setSortOrder(orders[which])
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun importFromUris(uris: List<Uri>) {
        lifecycleScope.launch {
            var imported = 0
            withContext(Dispatchers.IO) {
                val photoDir = File(filesDir, "photos").also { it.mkdirs() }
                for (uri in uris) {
                    try {
                        val seq = vm.nextSequence(categoryId)
                        val filename = "${categoryId}_${seq}_${System.currentTimeMillis()}.jpg"
                        val dest = File(photoDir, filename)
                        contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        val takenAt = readExifDate(dest)
                        vm.addPhoto(categoryId, filename, seq, takenAt)
                        imported++
                    } catch (_: Exception) { }
                }
            }
            Toast.makeText(this@CategoryActivity, "$imported photo(s) imported", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        if (adapter.selectionMode) {
            actionMode?.finish()
        } else {
            super.onBackPressed()
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    companion object {
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_CATEGORY_NAME = "extra_category_name"
    }
}
