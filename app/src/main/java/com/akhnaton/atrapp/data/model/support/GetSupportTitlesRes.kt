package com.akhnaton.atrapp.data.model.support
import com.google.gson.JsonElement


data class GetSupportTitlesRes(
    val status: Int,
    val message: String,
    val data: List<SupportTitle>?
)
data class CreateSupportTicketRes(
    val status: Int,
    val message: String,
    val data: JsonElement?
)

data class CreateSupportTicketData(
    val success: Boolean,
    val id: Int
)