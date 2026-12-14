package com.akhnaton.atrapp.ui.nav.profile.support

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import android.util.Patterns
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.GridLayoutManager
import com.akhnaton.atrapp.databinding.ActivitySupportBinding
import android.widget.ArrayAdapter
import com.akhnaton.atrapp.shared.BaseActivity
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.akhnaton.atrapp.R
import com.akhnaton.atrapp.data.model.support.SupportTitle
import com.akhnaton.atrapp.data.statuesValue.nav.profile.support.SupportIntent
import com.akhnaton.atrapp.data.statuesValue.nav.profile.support.SupportStatus
import com.akhnaton.atrapp.shared.DialogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import androidx.exifinterface.media.ExifInterface
import java.io.FileOutputStream
import android.graphics.Matrix
import com.akhnaton.atrapp.shared.InsetsHelper

class SupportActivity : BaseActivity() {

    private lateinit var binding: ActivitySupportBinding
    private lateinit var attachmentAdapter: AttachmentAdapter
    private val attachments = mutableListOf<Uri>()
    private val viewModel: SupportViewModel by viewModels()
    private var titles = listOf<SupportTitle>()
    private var selectedTitleId: String? = null

    private val pickAttachments =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach {
                contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                if (!attachments.contains(it)) {
                    attachments.add(it)
                }
            }
            attachmentAdapter.setList(attachments)
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySupportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        InsetsHelper.handleTopBottomKeyboard(binding.root)
        ViewCompat.requestApplyInsets(binding.root)
        attachmentAdapter = AttachmentAdapter(
            object : AttachmentAdapter.OnItemClickListener {
                override fun onRemove(item: Uri) {
                    attachments.remove(item)
                    attachmentAdapter.setList(attachments)
                }
            }
        )
        binding.actvTitle.setOnItemClickListener { parent, _, position, _ ->
            val name = parent.getItemAtPosition(position) as String
            selectedTitleId = titles.firstOrNull { it.title == name }?.id
            Log.d("SupportTitle", "selected id=$selectedTitleId name=$name")
        }

        fetchData()
        lifecycleScope.launch {
            viewModel.supportIntent.send(SupportIntent.GetTitles)
        }

        binding.rvAttachments.layoutManager = GridLayoutManager(this, 2)
        binding.rvAttachments.adapter = attachmentAdapter

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.llAddAttachment.setOnClickListener {
            pickAttachments.launch(
                arrayOf(
                    "image/*",
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "text/plain"
                )
            )
        }

        binding.btnSendTicket.setOnClickListener {
            if (validate()) sendTicket()
        }
    }

    private fun fetchData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.status.collect {
                    when (it) {
                        is SupportStatus.Loading -> {
                            binding.loadingOverlay.root.visibility = View.VISIBLE
                        }

                        is SupportStatus.GetTitles -> {
                            binding.loadingOverlay.root.visibility = View.GONE
                            if (it.res.status == 200) {
                                titles = it.res.data.orEmpty()
                                binding.actvTitle.setAdapter(
                                    ArrayAdapter(
                                        this@SupportActivity,
                                        android.R.layout.simple_dropdown_item_1line,
                                        titles.map { t -> t.title }
                                    )
                                )
                            } else {
                                showError(it.res.message)
                            }
                            viewModel.consumeStatus()
                        }

                        is SupportStatus.CreateTicket -> {
                            binding.loadingOverlay.root.visibility = View.GONE
                            if (it.res.status == 200) showSuccess(it.res.message)
                            else showError(it.res.message)
                            viewModel.consumeStatus()
                        }

                        is SupportStatus.Error -> {
                            binding.loadingOverlay.root.visibility = View.GONE
                            showError(it.message.orEmpty())
                            viewModel.consumeStatus()
                        }

                        else -> {}
                    }
                }
            }
        }
    }
    private fun validate(): Boolean {
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        if (selectedTitleId == null) {
            showError("اختر العنوان")
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("البريد الإلكتروني غير صحيح")
            return false
        }
        if (!Regex("^01\\d{9}$").matches(phone)) {
            showError("رقم التليفون غير صحيح")
            return false
        }
        if (binding.etDescription.text.toString().isBlank()) {
            showError("اكتب وصف المشكلة")
            return false
        }
        return true
    }

    private fun showError(message: String) {
        DialogUtils.showResultDialog(
            context = this,
            icon = R.drawable.ic_error,
            title = message,
            yesText = "تم"
        )
    }
    private fun showSuccess(message: String) {
        DialogUtils.showResultDialog(
            context = this,
            icon = R.drawable.ic_success,
            title = message,
            yesText = "تم",
            onConfirm = { finish() }
        )
    }
    private fun sendTicket() {
        val text = "text/plain".toMediaTypeOrNull()
        lifecycleScope.launch {
            val files = withContext(Dispatchers.IO) {
                attachments.mapIndexedNotNull { i, uri -> uriToPart(uri, i) }
            }.ifEmpty { null }

            viewModel.supportIntent.send(
                SupportIntent.CreateTicket(
                    titleId = selectedTitleId.orEmpty().toRequestBody(text),
                    description = binding.etDescription.text.toString().trim().toRequestBody(text),
                    phone = binding.etPhone.text.toString().trim().toRequestBody(text),
                    email = binding.etEmail.text.toString().trim().toRequestBody(text),
                    files = files
                )
            )
        }
    }

    private fun getFileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) return c.getString(i)
        }
        return "file_${System.currentTimeMillis()}"
    }

    private fun uriToPart(uri: Uri, index: Int): MultipartBody.Part? {
        return try {
            val name = getFileName(uri)
            val mime = contentResolver.getType(uri) ?: "application/octet-stream"

            if (mime.startsWith("image/")) {
                val file = compressImage(uri) ?: return null
                val jpgName = name.substringBeforeLast('.') + ".jpg"
                return MultipartBody.Part.createFormData(
                    "attachment[$index]", jpgName,
                    file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                )
            }

            val file = File(cacheDir, "${System.currentTimeMillis()}_$name")
            contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            MultipartBody.Part.createFormData(
                "attachment[$index]", name, file.asRequestBody(mime.toMediaTypeOrNull())
            )
        } catch (e: Exception) {
            null
        }
    }
    private fun compressImage(uri: Uri): File? {
        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
        var bitmap = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val orientation = contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
        }

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees != 0f) {
            val matrix = Matrix().apply { postRotate(degrees) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val file = File.createTempFile("support_img_", ".jpg", cacheDir)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 70, it) }
        return file
    }

}