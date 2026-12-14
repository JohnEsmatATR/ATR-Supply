package com.akhnaton.atrapp.data.model.support

import com.google.gson.annotations.SerializedName

data class SupportTitle(
    @SerializedName("ID") val id: String,
    @SerializedName("TITLE") val title: String
)