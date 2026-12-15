package com.looker.droidify.compose.settings.transfer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A code scanned from another device's QR code, waiting for Settings to act on it. Cleared the moment the
 * screen reads it, so it acts once and never again.
 */
class PendingCode {

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun set(code: String) {
        _pending.value = code
    }

    fun clear() {
        _pending.value = null
    }
}

/** The code of a device waiting to receive this one's data: the send dialog opens with it typed. */
val PendingTransferCode = PendingCode()

/** The code of a device waiting to be paired: the pairing starts with it. */
val PendingPairingCode = PendingCode()
