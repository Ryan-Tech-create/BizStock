package com.example.bizstock.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.bizstock.api.CloudinaryApi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageUtils {

    private fun getFileFromUri(context: Context, uri: Uri): File? {
        return try {
            // Log URI details for debugging
            Log.d("ImageUtils", "Processing URI: $uri, Scheme: ${uri.scheme}, Authority: ${uri.authority}")
            
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ImageUtils", "ContentResolver returned null InputStream for URI: $uri")
                return null
            }

            // Create a more unique temp file name to avoid collisions
            val file = File(context.cacheDir, "cloudinary_upload_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            
            if (file.exists() && file.length() > 0) {
                Log.d("ImageUtils", "Temporary file created successfully: ${file.absolutePath} (${file.length()} bytes)")
                file
            } else {
                Log.e("ImageUtils", "Created file is empty or missing")
                null
            }
        } catch (e: Exception) {
            Log.e("ImageUtils", "Critical failure converting URI to File", e)
            null
        }
    }

    suspend fun uploadToCloudinary(uri: Uri, context: Context): String? {
        val file = getFileFromUri(context, uri) ?: return null

        val requestFile = file.asRequestBody("image/jpeg".toMediaType())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)

        // Configuration
        val cloudName = "dykhhhkpa"
        val presetName = "bizstock_presets" // Ensure this is an UNSIGNED preset in Cloudinary
        val preset = presetName.toRequestBody("text/plain".toMediaType())

        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.cloudinary.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(CloudinaryApi::class.java)

        return try {
            Log.d("ImageUtils", "Starting upload to Cloudinary ($cloudName)...")
            val response = api.uploadImage(cloudName, body, preset)
            if (response.isSuccessful) {
                val url = response.body()?.secure_url
                Log.d("ImageUtils", "Upload SUCCESS: $url")
                url
            } else {
                val error = response.errorBody()?.string()
                Log.e("ImageUtils", "Upload FAILED with code ${response.code()}: $error")
                null
            }
        } catch (e: Exception) {
            Log.e("ImageUtils", "Upload EXCEPTION: ${e.message}", e)
            null
        } finally {
            if (file.exists()) {
                file.delete()
                Log.d("ImageUtils", "Temporary file deleted")
            }
        }
    }
}
