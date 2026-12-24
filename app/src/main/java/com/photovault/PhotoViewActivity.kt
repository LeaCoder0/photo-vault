package com.photovault

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ImageView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import coil.load
import com.photovault.data.Photo
import com.photovault.databinding.ActivityPhotoViewBinding
import kotlinx.coroutines.launch
import java.io.File

class PhotoViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhotoViewBinding
    private val vm: PhotoViewModel by viewModels()
    private val adapter = PhotoPagerAdapter()
    private var startPosition = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoViewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val categoryId = intent.getLongExtra(EXTRA_CATEGORY_ID, 0L)
        startPosition = intent.getIntExtra(EXTRA_START_POSITION, 0)

        binding.viewPager.adapter = adapter
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val photo = adapter.photos.getOrNull(position) ?: return
                supportActionBar?.title = "Photo #${photo.sequence}"
                supportActionBar?.subtitle = "${position + 1} of ${adapter.itemCount}"
            }
        })

        lifecycleScope.launch {
            vm.getPhotos(categoryId).collect { photos ->
                val first = adapter.itemCount == 0
                adapter.photos = photos
                adapter.notifyDataSetChanged()
                if (first && photos.isNotEmpty()) {
                    binding.viewPager.setCurrentItem(startPosition.coerceIn(0, photos.lastIndex), false)
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    inner class PhotoPagerAdapter : RecyclerView.Adapter<PhotoPagerAdapter.VH>() {
        var photos: List<Photo> = emptyList()

        inner class VH(val imageView: ImageView) : RecyclerView.ViewHolder(imageView)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val iv = ImageView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
            }
            return VH(iv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val photo = photos[position]
            holder.imageView.load(File(filesDir, "photos/${photo.filename}")) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
            }
        }

        override fun getItemCount() = photos.size
    }

    companion object {
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_START_POSITION = "extra_start_position"
    }
}
