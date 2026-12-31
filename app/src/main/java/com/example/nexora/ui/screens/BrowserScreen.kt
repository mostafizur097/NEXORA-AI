package com.example.nexora.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.core.SystemUtils
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.ui.theme.LocalNexoraColors
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    vm: NexoraViewModel,
    initialUrl: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    var urlInput by remember { mutableStateOf(initialUrl ?: "https://github.com") }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val summary by vm.browserSummary.collectAsStateWithLifecycle()
    val summarizing by vm.browserSummarizing.collectAsStateWithLifecycle()

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            urlInput = initialUrl
            webViewRef?.loadUrl(initialUrl)
        }
    }

    fun loadInput(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val dest = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        urlInput = dest
        webViewRef?.loadUrl(dest)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Browser Agent",
            subtitle = "Built-in WebView + AI page summary",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { SystemUtils.openExternalUrl(context, urlInput) }) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open external browser", tint = sem.cyan)
                }
            }
        )

        // Address bar & controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text("Search Google or enter URL") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("browser_url_input")
            )
            Button(
                onClick = { loadInput(urlInput) },
                modifier = Modifier.testTag("browser_go_button")
            ) { Text("Go") }
        }

        // Quick bookmarks + navigation row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward")
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    val wv = webViewRef ?: return@Button
                    wv.evaluateJavascript("(function(){return document.body ? document.body.innerText : '';})()") { raw ->
                        val parsed = try {
                            JSONTokener(raw).nextValue()?.toString().orEmpty()
                        } catch (_: Exception) {
                            raw.orEmpty()
                        }
                        vm.summarizeBrowserText(wv.url ?: urlInput, parsed)
                    }
                },
                modifier = Modifier.testTag("browser_summarize_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.padding(3.dp))
                Text("Summarize")
            }
        }

        // Quick bookmark chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "GitHub" to "https://github.com",
                "Google" to "https://www.google.com",
                "Wikipedia BN" to "https://bn.wikipedia.org",
                "Android Docs" to "https://developer.android.com"
            ).forEach { (label, link) ->
                Surface(
                    onClick = { loadInput(link) },
                    shape = CircleShape,
                    color = sem.glassFill,
                    border = BorderStroke(1.dp, sem.glassBorder)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = sem.cyan
            )
        }

        if (summarizing || summary.isNotBlank()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .heightIn(max = 180.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (summarizing) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = sem.cyan)
                        Text("AI Page Summary", style = MaterialTheme.typography.titleSmall, color = sem.cyan)
                    }
                    IconButton(onClick = { vm.clearBrowserSummary() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss summary")
                    }
                }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(summary.ifBlank { "Reading page..." }, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(urlInput)
                    webViewRef = this
                }
            }
        )
    }
}
