package com.photovault

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/** Returns the EXIF capture date of [file] in epoch millis, falling back to file lastModified. */
fun readExifDate(file: File): Long {
    return try {
        val exif = ExifInterface(file.absolutePath)
        val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        dateStr?.let {
            SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(it)?.time
        } ?: file.lastModified()
    } catch (_: Exception) {
        file.lastModified()
    }
}
