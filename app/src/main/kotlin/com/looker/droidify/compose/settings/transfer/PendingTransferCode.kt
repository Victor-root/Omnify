package com.looker.droidify.compose.settings.transfer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The code scanned from another device's QR code, waiting for Settings to open the send dialog with it
 * already typed. Cleared the moment the screen reads it, so it opens that dialog once and never again.
 */
object PendingTransferCode {

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun set(code: String) {
        _pending.value = code
    }

    fun clear() {
        _pending.value = null
    }
}
