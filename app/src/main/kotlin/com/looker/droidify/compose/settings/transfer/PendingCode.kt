package com.looker.droidify.compose.settings.transfer

import com.looker.droidify.data.backup.BackupCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What a QR code scanned from another device asks, waiting for Settings to act on it. Cleared the moment
 * the screen reads it, so it acts once and never again.
 */
class PendingCode<T : Any> {

    private val _pending = MutableStateFlow<T?>(null)
    val pending: StateFlow<T?> = _pending.asStateFlow()

    fun set(value: T) {
        _pending.value = value
    }

    fun clear() {
        _pending.value = null
    }
}

/** A device waiting to receive this one's data: the send dialog opens with its code typed, and what it
 *  asks for ticked. */
class TransferRequest(val code: String, val wanted: Set<BackupCategory>)

/** The device waiting to receive this one's data (see [TransferRequest]). */
val PendingTransferCode = PendingCode<TransferRequest>()

/** The code of a device waiting to be paired: the pairing starts with it. */
val PendingPairingCode = PendingCode<String>()
