package com.foodnote.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Copie les photos dans le stockage privé de l'application, réduites (1280 px max)
 * pour économiser l'espace et la mémoire sur les téléphones modestes.
 */
object ImageStore {
    private const val MAX_SIDE = 1280
    private const val JPEG_QUALITY = 85

    private fun imagesDir(context: Context) = File(context.filesDir, "images").also { it.mkdirs() }
    private fun cameraDir(context: Context) = File(context.cacheDir, "camera").also { it.mkdirs() }

    /** Fichier temporaire dans lequel l'appareil photo écrit sa capture. */
    fun newCameraFile(context: Context): File =
        File(cameraDir(context), "capture_${System.currentTimeMillis()}.jpg")

    /** Importe une image choisie dans la galerie. Retourne le chemin final, ou null en cas d'échec. */
    suspend fun importFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching { process(context) { context.contentResolver.openInputStream(uri) } }.getOrNull()
    }

    /** Importe une capture de l'appareil photo, puis supprime le fichier temporaire. */
    suspend fun importFromFile(context: Context, file: File): String? = withContext(Dispatchers.IO) {
        try {
            runCatching { process(context) { FileInputStream(file) } }.getOrNull()
        } finally {
            file.delete()
        }
    }

    fun delete(path: String?) {
        if (path != null) runCatching { File(path).delete() }
    }

    private fun process(context: Context, open: () -> InputStream?): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2

        val decoded = open()?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val degrees = open()?.use { rotationDegrees(it) } ?: 0
        val scale = MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
        val matrix = Matrix()
        if (scale < 1f) matrix.postScale(scale, scale)
        if (degrees != 0) matrix.postRotate(degrees.toFloat())

        val result = if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }

        val out = File(imagesDir(context), "img_${System.currentTimeMillis()}_${(0..9999).random()}.jpg")
        FileOutputStream(out).use { result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        return out.absolutePath
    }

    private fun rotationDegrees(input: InputStream): Int =
        when (
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
}
