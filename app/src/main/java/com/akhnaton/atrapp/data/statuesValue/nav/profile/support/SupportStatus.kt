package com.akhnaton.atrapp.data.statuesValue.nav.profile.support

import com.akhnaton.atrapp.data.model.support.CreateSupportTicketRes
import com.akhnaton.atrapp.data.model.support.GetSupportTitlesRes

sealed class SupportStatus {
    object Idle : SupportStatus()
    object Loading : SupportStatus()
    data class GetTitles(val res: GetSupportTitlesRes) : SupportStatus()
    data class Error(val message: String?) : SupportStatus()
    data class CreateTicket(val res: CreateSupportTicketRes) : SupportStatus()
}