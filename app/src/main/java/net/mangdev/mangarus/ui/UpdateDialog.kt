package net.mangdev.mangarus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.mangdev.mangarus.ota.UpdateInfo
import net.mangdev.mangarus.usage.UsageFormatter
import java.io.File

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(
        val info: UpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateUiState

    data class Downloaded(val info: UpdateInfo, val apk: File) : UpdateUiState
    data class Failed(val info: UpdateInfo?, val message: String) : UpdateUiState
}

/**
 * OTA popup: changelog + "Unduh sekarang" / "Nanti", then a progress bar
 * while downloading, then install. Never downloads without the tap.
 */
@Composable
fun UpdateDialog(
    state: UpdateUiState,
    currentVersion: String,
    onDownloadNow: (UpdateInfo) -> Unit,
    onLater: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onRetry: (UpdateInfo) -> Unit,
) {
    if (state is UpdateUiState.Hidden) return

    Dialog(
        onDismissRequest = {
            // While downloading, only the explicit Batal button dismisses.
            if (state !is UpdateUiState.Downloading) onLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = state !is UpdateUiState.Downloading,
            dismissOnClickOutside = state !is UpdateUiState.Downloading,
        ),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                when (state) {
                    is UpdateUiState.Available -> {
                        DialogTitle("Pembaruan tersedia")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "MangArus ${state.info.version} (${state.info.commit}) · " +
                                "versi sekarang $currentVersion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Catatan rilis",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = state.info.notes.ifBlank { "Tidak ada catatan rilis." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        DialogButtons(
                            dismissLabel = "Nanti",
                            onDismiss = onLater,
                            confirmLabel = "Unduh sekarang",
                            onConfirm = { onDownloadNow(state.info) },
                        )
                    }

                    is UpdateUiState.Downloading -> {
                        DialogTitle("Mengunduh pembaruan")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "MangArus ${state.info.version} (${state.info.commit})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        val fraction = if (state.totalBytes > 0L) {
                            (state.downloadedBytes.toFloat() / state.totalBytes.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            null
                        }
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                                drawStopIndicator = {},
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = buildString {
                                if (fraction != null) {
                                    append("${(fraction * 100).toInt()}% · ")
                                }
                                append(UsageFormatter.formatBytes(state.downloadedBytes))
                                if (state.totalBytes > 0L) {
                                    append(" dari ${UsageFormatter.formatBytes(state.totalBytes)}")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(onClick = onCancelDownload) {
                                Text("Batal")
                            }
                        }
                    }

                    is UpdateUiState.Downloaded -> {
                        DialogTitle("Siap dipasang")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "MangArus ${state.info.version} selesai diunduh. " +
                                "Pasang sekarang? Android akan meminta konfirmasi pemasangan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        DialogButtons(
                            dismissLabel = "Nanti",
                            onDismiss = onLater,
                            confirmLabel = "Pasang sekarang",
                            onConfirm = { onInstall(state.apk) },
                        )
                    }

                    is UpdateUiState.Failed -> {
                        DialogTitle("Pembaruan gagal")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        if (state.info != null) {
                            DialogButtons(
                                dismissLabel = "Tutup",
                                onDismiss = onLater,
                                confirmLabel = "Coba lagi",
                                onConfirm = { onRetry(state.info) },
                            )
                        } else {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.weight(1f))
                                Button(onClick = onLater) {
                                    Text("Tutup")
                                }
                            }
                        }
                    }

                    UpdateUiState.Hidden -> Unit
                }
            }
        }
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun DialogButtons(
    dismissLabel: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = onDismiss) {
            Text(dismissLabel)
        }
        Button(
            onClick = onConfirm,
            modifier = Modifier.padding(start = 8.dp),
        ) {
            Text(confirmLabel)
        }
    }
}
