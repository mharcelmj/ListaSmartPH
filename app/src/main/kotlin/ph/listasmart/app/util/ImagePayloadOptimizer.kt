package ph.listasmart.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OptimizedImagePayload(
  val previewBitmap: Bitmap,
  val base64Jpeg: String,
  val width: Int,
  val height: Int,
  val sizeKb: Int
)

object ImagePayloadOptimizer {
  private const val MAX_LONG_EDGE_PX = 1280
  private const val JPEG_QUALITY = 80

  fun createTempCameraUri(context: Context): Uri {
    val scansDir = File(context.cacheDir, "scans").apply { mkdirs() }
    val photoFile = File(scansDir, "lista_scan_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      photoFile
    )
  }

  /**
   * Fixes EXIF orientation, scales longest edge to <= 1280px, and compresses to JPEG ~80%
   * before Base64 encoding for fast, mobile-data-friendly Gemini Vision uploads.
   */
  suspend fun optimizeFromUri(context: Context, uri: Uri): OptimizedImagePayload =
    withContext(Dispatchers.IO) {
      val resolver = context.contentResolver

      // 1. Read EXIF orientation
      val orientation = resolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL
        )
      } ?: ExifInterface.ORIENTATION_NORMAL

      // 2. Decode bounds to pick safe inSampleSize and avoid OOM on high-res phone cameras
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
      }

      var sampleSize = 1
      val rawLongest = max(boundsOptions.outWidth, boundsOptions.outHeight)
      while (rawLongest / (sampleSize * 2) >= MAX_LONG_EDGE_PX) {
        sampleSize *= 2
      }

      val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
      } ?: throw IllegalStateException("Could not read image from device.")

      // 3. Apply EXIF rotation/flip + exact scaling to longest edge <= 1280px
      val rotated = applyExifOrientation(decoded, orientation)
      val scaled = scaleToMaxEdge(rotated, MAX_LONG_EDGE_PX)

      // 4. Compress JPEG ~80% & Base64 encode
      val output = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
      val jpegBytes = output.toByteArray()
      val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

      OptimizedImagePayload(
        previewBitmap = scaled,
        base64Jpeg = base64,
        width = scaled.width,
        height = scaled.height,
        sizeKb = (jpegBytes.size / 1024).coerceAtLeast(1)
      )
    }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleToMaxEdge(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
    val longest = max(bitmap.width, bitmap.height)
    if (longest <= maxEdgePx) return bitmap
    val scale = maxEdgePx.toFloat() / longest.toFloat()
    val newWidth = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val newHeight = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
  }
}
