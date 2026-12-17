package net.mangdev.mangarus.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import net.mangdev.mangarus.BuildConfig
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.StatusBarIconSize
import net.mangdev.mangarus.meter.SpeedUnit
import net.mangdev.mangarus.ui.components.Hairline
import net.mangdev.mangarus.ui.components.ScreenHeader
import net.mangdev.mangarus.ui.components.SectionLabel
import net.mangdev.mangarus.ui.components.ToggleRow
import net.mangdev.mangarus.ui.theme.ThemeMode
import net.mangdev.mangarus.usage.UsageFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PengaturanScreen(
    prefs: AppPreferences,
    hasNotifPermission: Boolean,
    hasUsagePermission: Boolean,
    onMeterEnabledChange: (Boolean) -> Unit,
    onStatusBarEnabledChange: (Boolean) -> Unit,
    onStatusBarIconSizeChange: (StatusBarIconSize) -> Unit,
    onStatusBarHighPriorityChange: (Boolean) -> Unit,
    onStatusBarUnitChange: (SpeedUnit) -> Unit,
    onPersistentNotifEnabledChange: (Boolean) -> Unit,
    onScreenOnOnlyChange: (Boolean) -> Unit,
    onQuotaWarningsEnabledChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSaveQuota: (quotaGb: Double, resetDay: Int) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onCheckForUpdate: () -> Unit,
    updateCheckInFlight: Boolean,
    onAutoUpdateCheckChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showQuotaDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        ScreenHeader(title = "Pengaturan", subtitle = "Meter, kuota, tema, dan izin")

        if (!hasNotifPermission || !hasUsagePermission) {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Ada izin yang belum aktif",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            if (!hasNotifPermission) {
                                append("Izin notifikasi belum aktif, jadi angka status bar tidak tampil. ")
                            }
                            if (!hasUsagePermission) {
                                append("Akses penggunaan belum aktif, jadi riwayat dan kuota disembunyikan.")
                            }
                        }.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SectionLabel("Meter")
        ToggleRow(
            title = "Meter aktif",
            subtitle = "Jalankan layanan latar pemantau kecepatan",
            checked = prefs.meterEnabled,
            onCheckedChange = onMeterEnabledChange,
        )
        Hairline()
        ToggleRow(
            title = "Angka di status bar",
            subtitle = "Indikator dinamis: arah dominan",
            checked = prefs.statusBarEnabled,
            onCheckedChange = onStatusBarEnabledChange,
        )
        if (prefs.statusBarEnabled) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ukuran angka",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusBarIconSize.entries.forEach { size ->
                    FilterChip(
                        selected = prefs.statusBarIconSize == size,
                        onClick = { onStatusBarIconSizeChange(size) },
                        label = { Text(size.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Satuan angka",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpeedUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = prefs.statusBarUnit == unit,
                        onClick = { onStatusBarUnitChange(unit) },
                        label = { Text(unit.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            ToggleRow(
                title = "Prioritas ikon tinggi",
                subtitle = "Ikon diurutkan paling depan di antara ikon aplikasi, " +
                    "tidak tergeser notifikasi lain. Posisi kiri/kanan ditentukan Android",
                checked = prefs.statusBarHighPriority,
                onCheckedChange = onStatusBarHighPriorityChange,
            )
        }
        Hairline()
        ToggleRow(
            title = "Notifikasi persisten",
            subtitle = "Dua baris: kecepatan + pemakaian. Mati = notifikasi diminimalkan " +
                "(Android mewajibkan notifikasi layanan latar)",
            checked = prefs.persistentNotifEnabled,
            onCheckedChange = onPersistentNotifEnabledChange,
        )
        Hairline()
        ToggleRow(
            title = "Hanya saat layar menyala",
            subtitle = "Meter jeda saat layar mati, hemat baterai",
            checked = prefs.screenOnOnly,
            onCheckedChange = onScreenOnOnlyChange,
        )

        SectionLabel("Kuota & tema")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showQuotaDialog = true }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kuota data seluler",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Ketuk untuk mengubah ukuran dan tanggal reset",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (prefs.quotaGb > 0.0) {
                    "${UsageFormatter.formatQuotaGb(prefs.quotaGb)} · reset tanggal ${prefs.quotaResetDay}"
                } else {
                    "Belum diatur"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Hairline()
        ToggleRow(
            title = "Peringatan kuota",
            subtitle = if (prefs.quotaGb > 0.0) {
                "Saat tersisa 20% dan 5%, sekali per ambang per periode"
            } else {
                "Atur kuota dulu agar peringatan bisa jalan"
            },
            checked = prefs.quotaWarningsEnabled,
            onCheckedChange = onQuotaWarningsEnabledChange,
        )
        Hairline()
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "Tema",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.themeMode == ThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                    label = { Text("Ikuti sistem") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
                FilterChip(
                    selected = prefs.themeMode == ThemeMode.LIGHT,
                    onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                    label = { Text("Terang") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
                FilterChip(
                    selected = prefs.themeMode == ThemeMode.DARK,
                    onClick = { onThemeModeChange(ThemeMode.DARK) },
                    label = { Text("Gelap") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Bahasa",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Indonesia",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionLabel("Izin")
        PermissionRow(
            title = "Akses penggunaan",
            subtitle = "Untuk riwayat Wi-Fi, data, dan per aplikasi",
            granted = hasUsagePermission,
            actionLabel = "Buka pengaturan",
            onAction = onOpenUsageSettings,
        )
        Hairline()
        PermissionRow(
            title = "Notifikasi",
            subtitle = "Untuk angka status bar dan peringatan kuota",
            granted = hasNotifPermission,
            actionLabel = "Izinkan",
            onAction = onRequestNotifPermission,
        )

        SectionLabel("Pembaruan")
        ToggleRow(
            title = "Periksa pembaruan otomatis",
            subtitle = "Cek versi baru saat aplikasi dibuka, unduh hanya bila Anda setuju",
            checked = prefs.autoUpdateCheckEnabled,
            onCheckedChange = onAutoUpdateCheckChange,
        )
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !updateCheckInFlight) { onCheckForUpdate() }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Periksa pembaruan",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Versi sekarang ${BuildConfig.VERSION_NAME} · kanal ${BuildConfig.UPDATE_CHANNEL}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (updateCheckInFlight) "Memeriksa…" else "Periksa",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        SectionLabel("Tentang")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Versi",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showQuotaDialog) {
        QuotaDialog(
            initialQuotaGb = prefs.quotaGb,
            initialResetDay = prefs.quotaResetDay,
            onDismiss = { showQuotaDialog = false },
            onSave = { quotaGb, resetDay ->
                onSaveQuota(quotaGb, resetDay)
                showQuotaDialog = false
            },
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (granted) "Diizinkan" else "Belum diizinkan",
                style = MaterialTheme.typography.labelLarge,
                color = if (granted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        if (!granted) {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun QuotaDialog(
    initialQuotaGb: Double,
    initialResetDay: Int,
    onDismiss: () -> Unit,
    onSave: (quotaGb: Double, resetDay: Int) -> Unit,
) {
    var quotaText by remember {
        mutableStateOf(
            if (initialQuotaGb > 0.0) {
                initialQuotaGb.toString().replace('.', ',').removeSuffix(",0")
            } else {
                ""
            },
        )
    }
    var resetDayText by remember { mutableStateOf(initialResetDay.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kuota data seluler") },
        text = {
            Column {
                OutlinedTextField(
                    value = quotaText,
                    onValueChange = { quotaText = it; errorText = null },
                    label = { Text("Ukuran kuota (GB)") },
                    placeholder = { Text("mis. 25") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = resetDayText,
                    onValueChange = { resetDayText = it; errorText = null },
                    label = { Text("Tanggal reset (1–31)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val quota = quotaText.trim().replace(',', '.').toDoubleOrNull()
                    val resetDay = resetDayText.trim().toIntOrNull()
                    when {
                        quota == null || quota <= 0.0 || quota > 10_000.0 ->
                            errorText = "Isi ukuran kuota lebih dari 0 GB."
                        resetDay == null || resetDay !in 1..31 ->
                            errorText = "Tanggal reset harus antara 1 dan 31."
                        else -> onSave(quota, resetDay)
                    }
                },
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (initialQuotaGb > 0.0) {
                    TextButton(onClick = { onSave(0.0, initialResetDay) }) {
                        Text("Hapus kuota")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        },
    )
}
