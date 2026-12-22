package com.looker.droidify.compose.settings.transfer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.R
import com.looker.droidify.compose.components.AccentAlertDialog
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.components.rememberTvTyping
import com.looker.droidify.compose.components.tvTypeOnOk
import com.looker.droidify.compose.settings.components.BackupCategoryChecklist
import com.looker.droidify.data.backup.BackupCategory
import com.looker.droidify.compose.components.QrCode
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.transfer.TransferFailure
import com.looker.droidify.transfer.sendDataLink

/**
 * Receiving: this device shows a code and holds it there until the sending device types it, then
 * applies what arrives.
 *
 * There is nothing to choose here, by design: no list of categories to work through, no direction to
 * settle, no question once the data is in. The screen tells the user the one thing they need to know,
 * which is where to type the code.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceTransferReceiveDialog(
    onDismiss: () -> Unit,
    onApplied: () -> Unit = {},
    title: String = stringResource(R.string.transfer_receive_title),
    // What the other device is asked to send, ticked there once it scans the QR code.
    wanted: Set<BackupCategory> = emptySet(),
    viewModel: DeviceTransferViewModel = hiltViewModel(),
) {
    val state by viewModel.receiving.collectAsStateWithLifecycle()

    // Tied to the dialog being on screen: the port opens when it appears and closes when it leaves,
    // so a session can never outlive the code that is being shown for it.
    DisposableEffect(Unit) {
        viewModel.startReceiving(onApplied)
        onDispose { viewModel.stopReceiving() }
    }

    AccentAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ReceiveContent(state, wanted)
            }
        },
        confirmButton = {
            when (state) {
                // A code that ran out or was guessed at too often is not a dead end: one tap replaces
                // it, without leaving the screen and coming back for the same thing.
                ReceiveState.Abandoned, ReceiveState.Expired -> TextButton(onClick = { viewModel.restartReceiving(onApplied) }) {
                    Text(stringResource(R.string.transfer_new_code))
                }

                else -> TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
        },
        dismissButton = {
            when (state) {
                ReceiveState.Abandoned, ReceiveState.Expired -> TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }

                else -> Unit
            }
        },
    )
}

/** Everything the receiving dialog can be showing, from the code itself through to what arrived. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReceiveContent(state: ReceiveState, wanted: Set<BackupCategory>) {
    when (state) {
        ReceiveState.Starting -> WorkingRow(stringResource(R.string.transfer_starting))

        is ReceiveState.ShowingCode -> {
            Text(
                text = stringResource(R.string.transfer_receive_DESC),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            CodeToShare(code = state.code, link = sendDataLink(state.code, wanted))
        }

        ReceiveState.Applying -> WorkingRow(stringResource(R.string.transfer_applying))

        ReceiveState.Done -> Message(stringResource(R.string.transfer_done))
        ReceiveState.NoNetwork -> Message(stringResource(R.string.transfer_no_network))
        ReceiveState.Abandoned -> Message(stringResource(R.string.transfer_abandoned))
        ReceiveState.Expired -> Message(stringResource(R.string.transfer_expired))
        ReceiveState.Failed -> Message(stringResource(R.string.transfer_failed))
    }
}

/**
 * The code a device shows for another to type, and the wait for it. A television has no camera, so the
 * code is also a QR code ([link]) for the other device's scanner, which spares typing it; beside the
 * typed code rather than above it, which would make the dialog taller than the screen.
 */
@Composable
internal fun CodeToShare(code: String, link: String) {
    if (LocalIsTelevision.current) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QrCode(content = link, size = QR_SIZE)
            Spacer(Modifier.width(24.dp))
            Column {
                Text(
                    text = stringResource(R.string.transfer_receive_qr_DESC),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                PairingCode(code)
                Spacer(Modifier.height(12.dp))
                WorkingRow(stringResource(R.string.transfer_waiting))
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            QrCode(content = link, size = QR_SIZE)
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.transfer_receive_qr_DESC),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            PairingCode(code)
        }
        Spacer(Modifier.height(20.dp))
        WorkingRow(stringResource(R.string.transfer_waiting))
    }
}

/**
 * The field the code another device shows is typed in, digits only, so nothing a numeric keypad cannot
 * produce ever reaches it and pasting something else cannot half-fill it. With [onScan], a button at
 * its end reads that device's QR code instead.
 */
@Composable
internal fun CodeField(typed: String, onTyped: (String) -> Unit, isError: Boolean, onScan: (() -> Unit)?) {
    val codeTyping = rememberTvTyping()
    OutlinedTextField(
        value = typed,
        onValueChange = { entered -> onTyped(entered.filter { it.isDigit() }) },
        singleLine = true,
        label = { Text(stringResource(R.string.transfer_code_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        isError = isError,
        keyboardActions = KeyboardActions(onAny = { codeTyping.stop() }),
        readOnly = codeTyping.readOnly,
        trailingIcon = onScan?.let { scan ->
            {
                IconButton(onClick = scan) {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_qrcode),
                        contentDescription = stringResource(R.string.scan_qr),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        modifier = Modifier.tvTypeOnOk(codeTyping).fillMaxWidth(),
    )
}

/** The code to type, on one line in monospace so no two digits can be misread from across a room: a
 *  code broken over two lines is unreadable, which is worse than a slightly smaller one. */
@Composable
private fun PairingCode(code: String) {
    Text(
        text = code,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        fontFamily = FontFamily.Monospace,
        fontSize = 32.sp,
        letterSpacing = 2.sp,
        maxLines = 1,
        softWrap = false,
        color = MaterialTheme.colorScheme.primary,
    )
}

/**
 * Sending: the user types the code the receiving device is showing, and that is the whole
 * interaction. Finding the device and handing the data over are one step, because there is nothing
 * to decide in between.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceTransferSendDialog(
    onDismiss: () -> Unit,
    // The code of a QR code just scanned, already typed for the user to send with a single tap.
    initialCode: String? = null,
    // What that QR code asks for, ticked in place of the usual choice.
    wanted: Set<BackupCategory> = emptySet(),
    // Opens the scanner for the receiving device's QR code; null where none can be scanned.
    onScan: (() -> Unit)? = null,
    viewModel: DeviceTransferViewModel = hiltViewModel(),
) {
    val state by viewModel.sending.collectAsStateWithLifecycle()
    val categories by viewModel.sendCategories.collectAsStateWithLifecycle()
    var typed by remember { mutableStateOf(initialCode.orEmpty()) }
    val orderedCategories = remember { BackupCategory.entries.toList() }

    // The view model outlives this dialog, so without this, closing it after a transfer and opening
    // it again would show the finished state from last time instead of an empty code field.
    DisposableEffect(Unit) {
        if (wanted.isNotEmpty()) viewModel.setSendCategories(wanted)
        onDispose { viewModel.resetSending() }
    }

    AccentAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.transfer_send_title)) },
        text = {
            // Scrollable because the category list is the same seven rows the backup dialog shows,
            // and on a phone that is already taller than a dialog.
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when (val current = state) {
                    is SendState.EnteringCode -> {
                        Text(
                            text = stringResource(R.string.transfer_send_DESC),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        CodeField(typed, { typed = it }, isError = current.error != null, onScan = onScan)
                        current.error?.let { failure ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(failure.messageRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.transfer_what_to_send),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        BackupCategoryChecklist(
                            categories = orderedCategories,
                            selected = categories,
                            onSelectedChange = viewModel::setSendCategories,
                        )
                    }

                    SendState.Working -> WorkingRow(stringResource(R.string.transfer_working))
                    SendState.Sent -> Message(stringResource(R.string.transfer_sent))
                }
            }
        },
        confirmButton = {
            if (state is SendState.EnteringCode) {
                TextButton(
                    onClick = { viewModel.sendTo(typed) },
                    enabled = typed.isNotBlank() && categories.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.transfer_send_action))
                }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
        },
        dismissButton = {
            if (state is SendState.EnteringCode) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** A spinner beside a line of status text, the shape every waiting state on both dialogs takes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WorkingRow(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SpinnerOrDots(Modifier.size(18.dp)) { CircularWavyProgressIndicator(it) }
        Spacer(Modifier.size(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** A finished state: one sentence saying what happened, and nothing else to do but close. */
@Composable
internal fun Message(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

internal fun TransferFailure.messageRes(): Int = when (this) {
    TransferFailure.NOT_FOUND -> R.string.transfer_error_not_found
    TransferFailure.UNREACHABLE -> R.string.transfer_error_unreachable
    TransferFailure.REJECTED -> R.string.transfer_error_rejected
    TransferFailure.IMPOSTOR -> R.string.transfer_error_impostor
}

/** The QR code of the receiving screen: large enough for a phone's camera across a room. */
private val QR_SIZE = 168.dp
