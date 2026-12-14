package com.akhnaton.atrapp.ui.nav.profile.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.akhnaton.atrapp.data.statuesValue.nav.profile.support.SupportIntent
import com.akhnaton.atrapp.data.statuesValue.nav.profile.support.SupportStatus
import com.akhnaton.atrapp.domain.SupportRepository
import okhttp3.RequestBody
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

class SupportViewModel : ViewModel() {

    val supportIntent = Channel<SupportIntent>(Channel.UNLIMITED)

    private val _status = MutableStateFlow<SupportStatus>(SupportStatus.Idle)
    val status: StateFlow<SupportStatus> get() = _status

    init {
        handleIntent()
    }

    private fun handleIntent() {
        viewModelScope.launch {
            supportIntent.consumeAsFlow().collect {
                when (it) {
                    is SupportIntent.GetTitles -> getTitles()
                    is SupportIntent.CreateTicket -> createTicket(
                        it.titleId, it.description, it.phone, it.email, it.files
                    )
                }
            }
        }
    }
    private fun createTicket(
        titleId: RequestBody,
        description: RequestBody,
        phone: RequestBody,
        email: RequestBody,
        files: List<MultipartBody.Part>?
    ) {
        viewModelScope.launch {
            _status.value = SupportStatus.Loading
            _status.value = try {
                SupportStatus.CreateTicket(
                    SupportRepository().createTicket(titleId, description, phone, email, files)
                )
            } catch (e: Exception) {
                SupportStatus.Error(e.message)
            }
        }
    }
    private fun getTitles() {
        viewModelScope.launch {
            _status.value = SupportStatus.Loading
            _status.value = try {
                SupportStatus.GetTitles(SupportRepository().getTitles())
            } catch (e: Exception) {
                SupportStatus.Error(e.message)
            }
        }
    }

    fun consumeStatus() {
        _status.value = SupportStatus.Idle
    }
}