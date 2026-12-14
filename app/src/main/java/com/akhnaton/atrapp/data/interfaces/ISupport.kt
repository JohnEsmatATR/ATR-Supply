package com.akhnaton.atrapp.data.interfaces

import com.akhnaton.atrapp.data.model.support.CreateSupportTicketRes
import com.akhnaton.atrapp.data.model.support.GetSupportTitlesRes
import com.akhnaton.atrapp.shared.ConstantLinks
import okhttp3.RequestBody
import okhttp3.MultipartBody
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface ISupport {

    @GET(ConstantLinks.GET_SUPPORT_TITLES)
    suspend fun getTitles(): GetSupportTitlesRes

    @Multipart
    @POST(ConstantLinks.CREATE_SUPPORT_TICKET)
    suspend fun createTicket(
        @Part("title_id") titleId: RequestBody,
        @Part("description") description: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("email") email: RequestBody,
        @Part files: List<MultipartBody.Part>?
    ): CreateSupportTicketRes

}