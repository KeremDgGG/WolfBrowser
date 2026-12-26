package com.wolfbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.wolfbrowser.app.BuildConfig
import com.wolfbrowser.app.browser.BrowserTab
import com.wolfbrowser.app.browser.DownloadEntry
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.browser.DownloadStatus
import com.wolfbrowser.app.browser.ExtensionManager
import com.wolfbrowser.app.browser.ExtensionPopupState
import com.wolfbrowser.app.browser.ExternalAppMatch
import com.wolfbrowser.app.browser.InstallPromptRequest
import com.wolfbrowser.app.browser.PendingDownload
import com.wolfbrowser.app.browser.formatByteSize
import com.wolfbrowser.app.data.DownloadMode
import com.wolfbrowser.app.data.SearchEngine
import com.wolfbrowser.app.data.extractHostLabel
import com.wolfbrowser.app.data.isUrlKeepAlive
import com.wolfbrowser.app.data.normalizeDomain
import com.wolfbrowser.app.theme.WolfThemeId
import com.wolfbrowser.app.update.ReleaseInfo
import com.wolfbrowser.app.update.UpdateState
import org.mozilla.geckoview.GeckoView

@Composable
fun QuickMenuSheet(
    activeTab: BrowserTab,
    isPrivateMode: Boolean,
    extensionManager: ExtensionManager,
    activeDownloadCount: Int,
    updateState: UpdateState,
    onTogglePrivateMode: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onHome: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val installed = extensionManager.extensions.filter { it.metaData.enabled }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionTile(Icons.Rounded.Add, "Yeni Sekme", Modifier.weight(1f)) { onNewTab(isPrivateMode) }
            MenuActionTile(
                icon = Icons.Rounded.VisibilityOff,
                label = if (isPrivateMode) "Normal" else "Gizli Mod",
                modifier = Modifier.weight(1f),
                highlighted = isPrivateMode,
                onClick = onTogglePrivateMode
            )
            MenuActionTile(Icons.Rounded.Home, "Ana Sayfa", Modifier.weight(1f), onClick = onHome)
            MenuActionTile(
                icon = if (activeTab.desktopMode.value) Icons.Rounded.Smartphone else Icons.Rounded.Computer,
                label = if (activeTab.desktopMode.value) "Mobil" else "Masaustu",
                modifier = Modifier.weight(1f),
                highlighted = activeTab.desktopMode.value,
                onClick = onToggleDesktop
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionTile(Icons.Rounded.Tab, "Sekmeler", Modifier.weight(1f), onClick = onOpenTabs)
            MenuActionTile(Icons.Rounded.Extension, "Eklentiler", Modifier.weight(1f), onClick = onOpenExtensions)
            MenuActionTile(
                icon = Icons.Rounded.Download,
                label = if (activeDownloadCount > 0) "Indir ($activeDownloadCount)" else "Indirmeler",
                modifier = Modifier.weight(1f),
                highlighted = activeDownloadCount > 0,
                onClick = onOpenDownloads
            )
            MenuActionTile(
                icon = Icons.Rounded.Settings,
                label = "Ayarlar",
                modifier = Modifier.weight(1f),
                highlighted = updateState is UpdateState.Available,
                onClick = onOpenSettings
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eklenti Seridi",
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Yonet",
                    color = colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onOpenExtensions)
                )
            }

            if (installed.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenExtensions),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "uBlock Origin, Tampermonkey veya .xpi eklentisi kurmak icin dokun",
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(installed, key = { it.id }) { ext ->
                        val icon = extensionManager.icons[ext.id]
                        val act = extensionManager.actionStates[ext.id]
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { extensionManager.triggerAction(ext) },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box {
                                    if (icon != null) {
                                        Image(
                                            bitmap = icon,
                                            contentDescription = ext.metaData.name,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Extension,
                                            null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    val badge = act?.badgeText
                                    if (!badge.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.primary)
                                                .padding(horizontal = 3.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                color = colors.onPrimary,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = ext.metaData.name ?: ext.id,
                                    color = colors.onSurface,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) colors.primary.copy(alpha = 0.22f) else colors.surfaceVariant.copy(alpha = 0.72f),
        border = if (highlighted) BorderStroke(1.dp, colors.primary.copy(alpha = 0.65f)) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(text = label, color = colors.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SettingsSheet(
    currentUrl: String,
    themeId: WolfThemeId,
    searchEngine: SearchEngine,
    downloadMode: DownloadMode,
    securePrivateMode: Boolean,
    trackingProtection: Boolean,
    keepAliveDomains: Set<String>,
    updateState: UpdateState,
    onSelectTheme: (WolfThemeId) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSelectDownloadMode: (DownloadMode) -> Unit,
    onToggleSecurePrivate: (Boolean) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onUpdateKeepAliveDomains: (Set<String>) -> Unit,
    onOpenExtensions: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (UpdateState.ReadyToInstall) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var domainInput by remember { mutableStateOf("") }
    val currentDomain = remember(currentUrl) {
        if (currentUrl == "wolf://home") "" else normalizeDomain(currentUrl)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.88f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Ayarlar", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gorunum ve Temalar", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(WolfThemeId.entries) { candidate ->
                    val selected = candidate == themeId
                    Surface(
                        modifier = Modifier
                            .width(134.dp)
                            .clickable { onSelectTheme(candidate) },
                        shape = RoundedCornerShape(16.dp),
                        color = candidate.previewBg,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) colors.primary else colors.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(candidate.previewAccent))
                                Box(Modifier.size(12.dp).clip(CircleShape).background(candidate.previewSurface))
                                if (selected) {
                                    Spacer(Modifier.weight(1f))
                                    Icon(Icons.Rounded.CheckCircle, null, tint = candidate.previewAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = candidate.title,
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF1B1D20) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = candidate.subtitle,
                                color = if (candidate == WolfThemeId.DAYLIGHT) Color(0xFF5D6168) else Color(0xFFA8B3C2),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Arama Motoru", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchEngine.entries) { engine ->
                    FilterChip(
                        selected = engine == searchEngine,
                        onClick = { onSelectSearchEngine(engine) },
                        label = { Text(engine.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gizlilik ve Koruma", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            SettingsSwitchRow(
                icon = Icons.Rounded.Security,
                title = "Gizli modda ekran goruntusu engelle",
                subtitle = "Son uygulamalar onizlemesini ve ekran kaydini gizler",
                checked = securePrivateMode,
                onCheckedChange = onToggleSecurePrivate
            )
            SettingsSwitchRow(
                icon = Icons.Rounded.Shield,
                title = "Dahili takipci engelleme",
                subtitle = "uBlock Origin kuruluysa cift taramayi onlemek icin kapat",
                checked = trackingProtection,
                onCheckedChange = onToggleTrackingProtection
            )
            OutlinedButton(onClick = onOpenExtensions, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Eklenti Yoneticisini Ac")
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Canli Tutma Beyaz Listesi", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Buradaki siteler arka plandayken aktif tutulur ve uyutulmaz.",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    placeholder = { Text("ornek: erolabs.com", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val cleaned = normalizeDomain(domainInput)
                        if (cleaned.isNotBlank()) {
                            onUpdateKeepAliveDomains(keepAliveDomains + cleaned)
                            domainInput = ""
                        }
                    }
                ) {
                    Text("Ekle", fontSize = 12.sp)
                }
            }
            if (currentDomain.isNotBlank() && currentDomain !in keepAliveDomains) {
                TextButton(
                    onClick = { onUpdateKeepAliveDomains(keepAliveDomains + currentDomain) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Acik siteyi ekle: $currentDomain", fontSize = 12.sp)
                }
            }
            keepAliveDomains.sorted().forEach { domain ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(domain, color = colors.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { onUpdateKeepAliveDomains(keepAliveDomains - domain) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, "Kaldir", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Indirme Yoneticisi", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DownloadMode.entries) { mode ->
                    FilterChip(
                        selected = mode == downloadMode,
                        onClick = { onSelectDownloadMode(mode) },
                        label = { Text(mode.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Uygulama Guncellemesi", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Surum ${BuildConfig.VERSION_NAME}", color = colors.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
                when (updateState) {
                    UpdateState.Idle -> OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                        Text("Guncellemeleri Denetle")
                    }
                    UpdateState.Checking -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("GitHub Releases kontrol ediliyor...", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                    is UpdateState.UpToDate -> {
                        Text("Uygulama guncel.", color = colors.primary, fontSize = 12.sp)
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Tekrar Denetle")
                        }
                    }
                    is UpdateState.Available -> {
                        Text("Yeni surum hazir: ${updateState.info.tagName}", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(updateState.info.notes, color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Button(onClick = { onDownloadUpdate(updateState.info) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Indir ve Guncelle")
                        }
                    }
                    is UpdateState.Downloading -> {
                        if (updateState.progress >= 0) {
                            LinearProgressIndicator(progress = { updateState.progress / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("Indiriliyor: %${updateState.progress}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Indiriliyor...", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                    is UpdateState.ReadyToInstall -> Button(onClick = { onInstallUpdate(updateState) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Kurulumu Baslat")
                    }
                    is UpdateState.Error -> {
                        Text(updateState.message, color = colors.error, fontSize = 12.sp)
                        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Tekrar Dene")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colors.onSurfaceVariant, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ExtensionsSheet(
    manager: ExtensionManager,
    onPickLocalXpi: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var installInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.86f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Eklentiler", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { manager.refresh() }) { Text("Yenile") }
        }

        OutlinedTextField(
            value = installInput,
            onValueChange = { installInput = it },
            placeholder = { Text("Mozilla eklenti veya .xpi baglantisi", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (installInput.isNotBlank()) {
                        manager.installFromUrl(installInput)
                        installInput = ""
                    }
                },
                enabled = !manager.isBusy.value && installInput.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Baglantidan Kur", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onPickLocalXpi,
                enabled = !manager.isBusy.value,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(".xpi Sec", fontSize = 12.sp)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val presets = listOf(
                "uBlock Origin" to "https://addons.mozilla.org/firefox/addon/ublock-origin/",
                "Tampermonkey" to "https://addons.mozilla.org/firefox/addon/tampermonkey/",
                "Dark Reader" to "https://addons.mozilla.org/firefox/addon/darkreader/"
            )
            items(presets) { (name, url) ->
                FilterChip(
                    selected = false,
                    onClick = { manager.installFromUrl(url) },
                    label = { Text("+ $name", fontSize = 12.sp) }
                )
            }
        }

        if (manager.isBusy.value) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val statusMsg = manager.message.value
        if (!statusMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusMsg, color = colors.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { manager.message.value = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))

        if (manager.extensions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("Henuz kurulu eklenti yok.", color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(manager.extensions, key = { it.id }) { ext ->
                    val icon = manager.icons[ext.id]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(icon, null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
                            } else {
                                Icon(Icons.Rounded.Extension, null, tint = colors.primary, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ext.metaData.name ?: ext.id,
                                    color = colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "v${ext.metaData.version ?: "?"}",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = ext.metaData.enabled,
                                onCheckedChange = { manager.toggleEnabled(ext, it) }
                            )
                            IconButton(onClick = { manager.uninstall(ext) }) {
                                Icon(Icons.Rounded.Delete, "Kaldir", tint = colors.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsSheet(downloadHelper: DownloadHelper) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Indirmeler", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (downloadHelper.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("Henuz indirme yapilmadi.", color = colors.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(downloadHelper.entries, key = { it.id }) { entry ->
                    DownloadItemCard(
                        entry = entry,
                        onCancel = { downloadHelper.cancelDownload(entry) },
                        onOpen = { downloadHelper.openDownloadedFile(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    entry: DownloadEntry,
    onCancel: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val done = entry.downloadedBytes.value
    val total = entry.totalBytes
    val status = entry.status.value

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.fileName, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val info = when (status) {
                        DownloadStatus.DOWNLOADING -> if (total > 0L) "${formatByteSize(done)} / ${formatByteSize(total)}" else formatByteSize(done)
                        DownloadStatus.COMPLETED -> "Tamamlandi - ${formatByteSize(done)}"
                        DownloadStatus.CANCELED -> "Iptal edildi"
                        DownloadStatus.FAILED -> entry.message.value.ifBlank { "Indirme hatasi" }
                    }
                    Text(info, color = colors.onSurfaceVariant, fontSize = 11.sp)
                }
                when (status) {
                    DownloadStatus.DOWNLOADING -> IconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, "Iptal", tint = colors.error)
                    }
                    DownloadStatus.COMPLETED -> IconButton(onClick = onOpen) {
                        Icon(Icons.Rounded.OpenInNew, "Ac", tint = colors.primary)
                    }
                    else -> Unit
                }
            }
            if (status == DownloadStatus.DOWNLOADING) {
                if (total > 0L) {
                    LinearProgressIndicator(
                        progress = { (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun TabSwitcherSheet(
    allTabs: List<BrowserTab>,
    activeTabId: String,
    isPrivateMode: Boolean,
    keepAliveDomains: Set<String>,
    onSwitchMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onClearPrivateTabs: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val normalCount = allTabs.count { !it.isPrivate }
    val privateCount = allTabs.count { it.isPrivate }
    val showing = allTabs.filter { it.isPrivate == isPrivateMode }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isPrivateMode,
                onClick = { onSwitchMode(false) },
                label = { Text("Normal $normalCount", fontSize = 12.sp) }
            )
            FilterChip(
                selected = isPrivateMode,
                onClick = { onSwitchMode(true) },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(15.dp)) },
                label = { Text("Gizli $privateCount", fontSize = 12.sp) }
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onNewTab(isPrivateMode) }) {
                Icon(Icons.Rounded.Add, "Yeni Sekme", tint = colors.primary)
            }
        }

        if (isPrivateMode && privateCount > 0) {
            OutlinedButton(onClick = onClearPrivateTabs, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tum Gizli Sekmeleri Kapat", fontSize = 12.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(showing, key = { it.id }) { tab ->
                val selected = tab.id == activeTabId
                val keepAlive = isUrlKeepAlive(tab.url.value, keepAliveDomains)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTab(tab.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceVariant.copy(alpha = 0.55f),
                    border = if (selected) BorderStroke(1.5.dp, colors.primary) else BorderStroke(1.dp, colors.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (selected) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tab.title.value, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(extractHostLabel(tab.url.value), color = colors.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (keepAlive) {
                            Icon(Icons.Rounded.Bolt, "Canli tutuluyor", tint = colors.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { onCloseTab(tab.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, "Kapat", tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionPopupSheet(
    popup: ExtensionPopupState,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(popup.title, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Kapat") }
            }
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx -> GeckoView(ctx).apply { setSession(popup.session) } },
                update = { view ->
                    if (view.session !== popup.session) {
                        if (view.session != null) view.releaseSession()
                        view.setSession(popup.session)
                    }
                }
            )
        }
    }
}

@Composable
fun InstallPromptDialog(request: InstallPromptRequest) {
    var allowPrivate by remember(request) { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = { request.onDecision(false, false) },
        title = { Text("Eklenti Kurulsun mu?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(request.extension.metaData.name ?: request.extension.id, fontWeight = FontWeight.SemiBold)
                if (request.permissions.isNotEmpty()) {
                    Text("Izinler: ${request.permissions.joinToString(", ")}", fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Gizli modda calissin", fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(checked = allowPrivate, onCheckedChange = { allowPrivate = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { request.onDecision(true, allowPrivate) }) { Text("Kur") }
        },
        dismissButton = {
            TextButton(onClick = { request.onDecision(false, false) }) { Text("Vazgec") }
        }
    )
}

@Composable
fun DownloadChooserDialog(
    pending: PendingDownload,
    downloadHelper: DownloadHelper
) {
    AlertDialog(
        onDismissRequest = { downloadHelper.dismissPending() },
        title = { Text("Indirme Secimi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pending.fileName, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (pending.contentLength > 0L) {
                    Text("Boyut: ${formatByteSize(pending.contentLength)}", fontSize = 12.sp)
                }
                Button(onClick = { downloadHelper.startInternalDownload(pending) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Wolf Dahili Indir")
                }
                if (downloadHelper.isOneDmInstalled()) {
                    OutlinedButton(
                        onClick = {
                            downloadHelper.openInExternalManager(
                                pending,
                                listOf("idm.internet.download.manager.plus", "idm.internet.download.manager", "idm.internet.download.manager.adm.lite"),
                                "1DM"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("1DM ile Indir") }
                }
                if (downloadHelper.isAdmInstalled()) {
                    OutlinedButton(
                        onClick = {
                            downloadHelper.openInExternalManager(pending, listOf("com.dv.adm.pay", "com.dv.adm"), "ADM")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ADM ile Indir") }
                }
                OutlinedButton(onClick = { downloadHelper.openSystemChooser(pending) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Diger Uygulama Sec")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { downloadHelper.dismissPending() }) { Text("Iptal") }
        }
    )
}

@Composable
fun AppLinkPickerDialog(
    url: String,
    matches: List<ExternalAppMatch>,
    onPick: (ExternalAppMatch) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uygulamada Ac") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(extractHostLabel(url), fontSize = 12.sp)
                matches.forEach { match ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(match) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(match.icon, null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                            Spacer(Modifier.width(10.dp))
                            Text(match.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}