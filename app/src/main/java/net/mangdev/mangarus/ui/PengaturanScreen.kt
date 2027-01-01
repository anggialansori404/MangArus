package net.mangdev.mangarus.ui

import android.os.Build

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.mangdev.mangarus.BuildConfig
import net.mangdev.mangarus.R
import net.mangdev.mangarus.data.AppPreferences
import net.mangdev.mangarus.data.IconMode
import net.mangdev.mangarus.data.StatusBarIconSize
import net.mangdev.mangarus.meter.SpeedUnit
import net.mangdev.mangarus.ui.components.MangIcon
import net.mangdev.mangarus.ui.components.ScreenHeader
import net.mangdev.mangarus.ui.components.SectionLabel
import net.mangdev.mangarus.ui.components.SettingCard
import net.mangdev.mangarus.ui.components.SettingChipsCard
import net.mangdev.mangarus.ui.components.SettingToggleCard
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
    onLiveUpdateEnabledChange: (Boolean) -> Unit,
    onIconModeChange: (IconMode) -> Unit,
    onRequestAddTile: () -> Unit,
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
    var showAbout by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        ScreenHeader(
            title = "Pengaturan",
            subtitle = "Meter, kuota, tema, dan izin",
            chipLabel = "v${BuildConfig.VERSION_NAME}",
        )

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
        SettingToggleCard(
            icon = MangIcon.GAUGE,
            title = "Meter aktif",
            subtitle = "Jalankan layanan latar pemantau kecepatan",
            checked = prefs.meterEnabled,
            onCheckedChange = onMeterEnabledChange,
        )
        SettingToggleCard(
            icon = MangIcon.DOWN,
            title = "Angka di status bar",
            subtitle = "Indikator dinamis: arah dominan",
            checked = prefs.statusBarEnabled,
            onCheckedChange = onStatusBarEnabledChange,
        )
        if (Build.MANUFACTURER.lowercase() in setOf("oppo", "oneplus", "realme")) {
            Text(
                text = "ColorOS 15+ mengganti ikon kecil notifikasi dengan ikon " +
                    "aplikasi, jadi ikon status bar disembunyikan di perangkat " +
                    "ini. Angka tetap ada di panel notifikasi/quick settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
        if (prefs.statusBarEnabled) {
            SettingChipsCard(title = "Ukuran angka") {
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
            }
            SettingChipsCard(title = "Satuan angka") {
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
            }
            SettingToggleCard(
                icon = MangIcon.UP,
                title = "Prioritas ikon tinggi",
                subtitle = "Ikon diurutkan paling depan di antara ikon aplikasi, " +
                    "tidak tergeser notifikasi lain. Posisi kiri/kanan ditentukan Android",
                checked = prefs.statusBarHighPriority,
                onCheckedChange = onStatusBarHighPriorityChange,
            )
            SettingToggleCard(
                icon = MangIcon.BELL,
                title = "Live notification",
                subtitle = "Chip kecepatan Android 16+ di status bar/kapsul. " +
                    "Mati secara bawaan; nyalakan hanya bila ROM mendukung",
                checked = prefs.liveUpdateEnabled,
                onCheckedChange = onLiveUpdateEnabledChange,
            )
            SettingChipsCard(title = "Ikon status bar") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.iconMode == mode,
                        onClick = { onIconModeChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
            Text(
                text = "Otomatis menyembunyikan di ColorOS (" +
                    Build.MANUFACTURER + " / " + Build.BRAND +
                    "). Tampilkan memaksa ikon angka normal, mis. bila modul " +
                    "LSPosed sudah memperbaiki ikon ColorOS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            }
            SettingCard(
                icon = MangIcon.BELL,
                title = "Tambah tile Quick Settings",
                subtitle = "Kecepatan langsung di panel QS, tanpa ikon status bar. " +
                    "Di ColorOS mode ini otomatis: layanan latar tidak jalan",
                onClick = onRequestAddTile,
            )
        }
        SettingToggleCard(
            icon = MangIcon.BELL,
            title = "Notifikasi persisten",
            subtitle = "Dua baris: kecepatan + pemakaian. Mati = notifikasi diminimalkan " +
                "(Android mewajibkan notifikasi layanan latar)",
            checked = prefs.persistentNotifEnabled,
            onCheckedChange = onPersistentNotifEnabledChange,
        )
        SettingToggleCard(
            icon = MangIcon.MOON,
            title = "Hanya saat layar menyala",
            subtitle = "Meter jeda saat layar mati, hemat baterai",
            checked = prefs.screenOnOnly,
            onCheckedChange = onScreenOnOnlyChange,
        )

        SectionLabel("Kuota & tema")
        SettingCard(
            icon = MangIcon.QUOTA,
            title = "Kuota data seluler",
            subtitle = "Ketuk untuk mengubah ukuran dan tanggal reset",
            onClick = { showQuotaDialog = true },
        ) {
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
        SettingToggleCard(
            icon = MangIcon.WARN,
            title = "Peringatan kuota",
            subtitle = if (prefs.quotaGb > 0.0) {
                "Saat tersisa 20% dan 5%, sekali per ambang per periode"
            } else {
                "Atur kuota dulu agar peringatan bisa jalan"
            },
            checked = prefs.quotaWarningsEnabled,
            onCheckedChange = onQuotaWarningsEnabledChange,
        )
        SettingChipsCard(title = "Tema") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
        SettingCard(
            icon = MangIcon.LANG,
            title = "Bahasa",
            subtitle = "Bahasa tampilan aplikasi",
        ) {
            Text(
                text = "Indonesia",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionLabel("Izin")
        PermissionRow(
            icon = MangIcon.SIGNAL,
            title = "Akses penggunaan",
            subtitle = "Untuk riwayat Wi-Fi, data, dan per aplikasi",
            granted = hasUsagePermission,
            actionLabel = "Buka pengaturan",
            onAction = onOpenUsageSettings,
        )
        PermissionRow(
            icon = MangIcon.BELL,
            title = "Notifikasi",
            subtitle = "Untuk angka status bar dan peringatan kuota",
            granted = hasNotifPermission,
            actionLabel = "Izinkan",
            onAction = onRequestNotifPermission,
        )

        SectionLabel("Pembaruan")
        SettingToggleCard(
            icon = MangIcon.UPDATE,
            title = "Periksa pembaruan otomatis",
            subtitle = "Cek versi baru saat aplikasi dibuka, unduh hanya bila Anda setuju",
            checked = prefs.autoUpdateCheckEnabled,
            onCheckedChange = onAutoUpdateCheckChange,
        )
        SettingCard(
            icon = MangIcon.UPDATE,
            title = "Periksa pembaruan",
            subtitle = "Versi sekarang ${BuildConfig.VERSION_NAME} · kanal ${BuildConfig.UPDATE_CHANNEL}",
            onClick = if (updateCheckInFlight) null else onCheckForUpdate,
        ) {
            Text(
                text = if (updateCheckInFlight) "Memeriksa…" else "Periksa",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        SectionLabel("Tentang")
        SettingCard(
            icon = MangIcon.INFO,
            title = "MangArus",
            subtitle = "Meter kecepatan + pemakaian data",
            onClick = { showAbout = true },
        ) {
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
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
    icon: MangIcon,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    SettingCard(
        icon = icon,
        title = title,
        subtitle = subtitle,
    ) {
        if (granted) {
            Text(
                text = "Diizinkan",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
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


@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Real launcher icon: blue background + foreground mark.
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B57D0)),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "MangArus",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Meter kecepatan & pemakaian data",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AboutChip("v${BuildConfig.VERSION_NAME}")
                            AboutChip("kanal ${BuildConfig.UPDATE_CHANNEL}")
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                androidx.compose.material3.HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Spacer(Modifier.height(8.dp))
                listOf(
                    "Pengembang" to "Anggi Al Ansori (Kang Anggi)",
                    "Implementasi" to "Android · Kotlin + Compose",
                    "Server tes" to "Cloudflare speed test",
                    "Repositori" to "github.com/anggialansori404/MangArus",
                    "Pembaruan" to "OTA via GitHub Releases",
                ).forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.6f).padding(start = 12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Data hanya tersimpan di perangkat ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )
}

@Composable
private fun AboutChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
