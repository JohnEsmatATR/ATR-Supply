package com.akhnaton.atrapp.domain

import com.akhnaton.atrapp.data.interfaces.ISupport
import com.akhnaton.atrapp.shared.RetrofitClient
import okhttp3.RequestBody
import okhttp3.MultipartBody

class SupportRepository {

    private val retrofit = RetrofitClient.getInstance(ISupport::class.java)

    suspend fun getTitles() = retrofit.getTitles()

    suspend fun createTicket(
        titleId: RequestBody,
        description: RequestBody,
        phone: RequestBody,
        email: RequestBody,
        files: List<MultipartBody.Part>?
    ) = retrofit.createTicket(titleId, description, phone, email, files)
}