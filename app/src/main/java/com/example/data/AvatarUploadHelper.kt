package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class AvatarUploadHelper(
    private val context: Context,
    private val storage: FirebaseStorage = Firebase.storage
) {
    suspend fun uploadAvatar(uid: String, imageUri: Uri): Result<String> {
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لرفع الصورة"))
        }
        return try {
            val jpegBytes = withContext(Dispatchers.IO) {
                prepareCompressedAvatarBytes(imageUri)
            }
            val avatarRef = storage.reference.child("avatars/$uid.jpg")
            val metadata = storageMetadata {
                contentType = "image/jpeg"
                setCustomMetadata("ownerUid", uid)
            }
            avatarRef.putBytes(jpegBytes, metadata).await()
            val downloadUrl = avatarRef.downloadUrl.await().toString().trim()
            if (downloadUrl.isBlank()) {
                return Result.failure(IllegalStateException("تم رفع الصورة لكن تعذر الحصول على رابطها"))
            }
            if (downloadUrl.length > 1000) {
                return Result.failure(IllegalStateException("رابط الصورة أطول من الحد المسموح به"))
            }
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Avatar upload failed for uid=$uid", e)
            Result.failure(IllegalStateException(formatStorageError(e), e))
        }
    }

    private fun prepareCompressedAvatarBytes(uri: Uri): ByteArray {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: throw IllegalStateException("تعذر قراءة الصورة المختارة من الجهاز")

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalStateException("الملف المختار ليس صورة صالحة")
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("تعذر فك ترميز الصورة المختارة")

        val rotationDegrees = readExifRotationDegrees(uri)
        val oriented = rotateIfNeeded(decoded, rotationDegrees)
        val resized = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)

        val output = ByteArrayOutputStream()
        var quality = INITIAL_JPEG_QUALITY
        resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
        while (output.size() > MAX_UPLOAD_BYTES && quality > MIN_JPEG_QUALITY) {
            output.reset()
            quality -= 12
            resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
        }

        if (resized !== oriented) resized.recycle()
        if (oriented !== decoded) oriented.recycle()
        decoded.recycle()

        val bytes = output.toByteArray()
        if (bytes.isEmpty()) {
            throw IllegalStateException("تعذر ضغط الصورة قبل الرفع")
        }
        if (bytes.size > HARD_LIMIT_BYTES) {
            throw IllegalStateException("حجم الصورة كبير جداً (الحد الأقصى 5 ميجابايت)")
        }
        return bytes
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    private fun readExifRotationDegrees(uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun formatStorageError(error: Exception): String {
        val storageError = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<StorageException>()
            .firstOrNull()
        return when (storageError?.errorCode) {
            StorageException.ERROR_BUCKET_NOT_FOUND,
            StorageException.ERROR_PROJECT_NOT_FOUND ->
                "تعذر رفع الصورة: خدمة Firebase Storage غير مفعّلة بعد. افتح Firebase Console وفعّل Storage للمشروع."
            StorageException.ERROR_NOT_AUTHORIZED ->
                "تم رفض رفع الصورة بسبب صلاحيات Firebase Storage. تأكد من نشر قواعد storage.rules في Firebase Console."
            StorageException.ERROR_NOT_AUTHENTICATED ->
                "يجب تسجيل الدخول بحساب Google أولاً لرفع الصورة."
            StorageException.ERROR_OBJECT_NOT_FOUND ->
                "تعذر العثور على مساحة التخزين أو الملف في Firebase Storage. تأكد من تفعيل Storage ونشر القواعد."
            StorageException.ERROR_QUOTA_EXCEEDED ->
                "تجاوزت مساحة Firebase Storage الحد المسموح به."
            StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                "انقطع الاتصال أثناء رفع الصورة. تحقق من الإنترنت وحاول مرة أخرى."
            else -> {
                val msg = error.localizedMessage ?: "خطأ غير متوقع"
                "تعذر رفع الصورة إلى Firebase Storage: $msg"
            }
        }
    }

    private companion object {
        const val TAG = "AvatarUploadHelper"
        const val MAX_DIMENSION_PX = 640
        const val INITIAL_JPEG_QUALITY = 84
        const val MIN_JPEG_QUALITY = 48
        const val MAX_UPLOAD_BYTES = 1_500_000
        const val HARD_LIMIT_BYTES = 5 * 1024 * 1024 - 1
    }
}
