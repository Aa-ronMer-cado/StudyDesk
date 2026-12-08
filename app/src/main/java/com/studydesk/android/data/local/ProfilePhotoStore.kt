package com.studydesk.android.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

internal class ProfilePhotoStore(context: Context, folder: String = "teacher-photos") {
    private val resolver = context.contentResolver
    private val directory = File(context.filesDir, folder)

    fun copy(uri: Uri): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Unreadable image")

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Unreadable image")

        directory.mkdirs()
        val file = File(directory, "${UUID.randomUUID()}.png")
        var saved = false
        try {
            file.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException("Cannot save image")
            }
            saved = true
            return file.name
        } finally {
            bitmap.recycle()
            if (!saved) file.delete()
        }
    }

    fun delete(fileName: String?) {
        fileName?.let { File(directory, it).delete() }
    }

    suspend fun read(fileName: String?): Bitmap? = withContext(Dispatchers.IO) {
        fileName?.let { BitmapFactory.decodeFile(File(directory, it).path) }
    }
}
