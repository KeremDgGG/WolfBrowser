package com.wolfbrowser.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wolfbrowser.app.browser.DownloadHelper
import com.wolfbrowser.app.data.WolfStrings
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoWebExecutor
import org.mozilla.geckoview.WebRequest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkContextMenu(
    s: WolfStrings,
    runtime: GeckoRuntime,
    element: GeckoSession.ContentDelegate.ContextElement,
    pageUrl: String,
    isPrivate: Boolean,
    downloadHelper: DownloadHelper,
    onOpenUrlInTab: (String, Boolean, Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val link = element.linkUri?.takeIf { it.isNotBlank() }
    val source = element.srcUri?.takeIf { it.isNotBlank() }
    val image = source.takeIf { element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE }
    val video = source.takeIf { element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_VIDEO }
    val audio = source.takeIf { element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_AUDIO }
    val header = element.title?.takeIf { it.isNotBlank() }
        ?: element.altText?.takeIf { it.isNotBlank() }
        ?: link
        ?: source.orEmpty()

    val copy: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("url", value))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) onNotify(s.menuCopied)
    }

    val share: (String) -> Unit = { value ->
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, value)
        }
        runCatching { context.startActivity(Intent.createChooser(send, null)) }
    }

    val download: (String) -> Unit = { address ->
        if (address.startsWith("blob:", true)) {
            onNotify(s.menuNotDownloadable)
        } else {
            runCatching {
                val request = WebRequest.Builder(address)
                    .referrer(pageUrl.takeIf { it.startsWith("http", true) })
                    .build()
                val flags = if (isPrivate) GeckoWebExecutor.FETCH_FLAGS_PRIVATE else GeckoWebExecutor.FETCH_FLAGS_NONE
                GeckoWebExecutor(runtime).fetch(request, flags).accept(
                    { response ->
                        if (response != null && response.statusCode < 400) {
                            downloadHelper.saveDirectly(response, pageUrl)
                        } else {
                            onNotify(s.menuNotDownloadable)
                        }
                    },
                    { _ -> onNotify(s.menuNotDownloadable) }
                )
            }.onFailure { onNotify(s.menuNotDownloadable) }
        }
    }

    val item: @Composable (String, () -> Unit) -> Unit = { label, action ->
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onDismiss()
                    action()
                }
                .padding(horizontal = 24.dp, vertical = 14.dp)
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            Text(
                text = header,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            HorizontalDivider()

            if (link != null) {
                item(s.menuOpenNewTab) { onOpenUrlInTab(link, true, isPrivate) }
                if (!isPrivate) item(s.menuOpenPrivateTab) { onOpenUrlInTab(link, true, true) }
                item(s.menuCopyLink) { copy(link) }
                item(s.menuShareLink) { share(link) }
                item(s.menuDownloadLink) { download(link) }
            }
            if (image != null) {
                if (link != null) HorizontalDivider()
                item(s.menuSaveImage) { download(image) }
                item(s.menuOpenImage) { onOpenUrlInTab(image, true, isPrivate) }
                if (!image.startsWith("data:", true)) {
                    item(s.menuCopyImageAddress) { copy(image) }
                    item(s.menuShareImageAddress) { share(image) }
                }
            }
            if (video != null) item(s.menuSaveVideo) { download(video) }
            if (audio != null) item(s.menuSaveAudio) { download(audio) }
        }
    }
}
