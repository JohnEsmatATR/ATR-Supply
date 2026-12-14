package com.akhnaton.atrapp.data.statuesValue.nav.profile.support

import okhttp3.RequestBody
import okhttp3.MultipartBody

sealed class SupportIntent {
    object GetTitles : SupportIntent()
    data class CreateTicket(
        val titleId: RequestBody,
        val description: RequestBody,
        val phone: RequestBody,
        val email: RequestBody,
        val files: List<MultipartBody.Part>?
    ) : SupportIntent()
}