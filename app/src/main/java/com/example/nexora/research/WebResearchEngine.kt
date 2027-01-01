package com.example.nexora.research

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.TimeUnit

data class ResearchSnapshot(
    val targetUrl: String,
    val domain: String,
    val resolvedIps: List<String>,
    val httpStatus: Int,
    val pageTitle: String,
    val metaDescription: String,
    val headers: List<Pair<String, String>>,
    val securityScoreNote: String,
    val error: String? = null
)

object WebResearchEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun inspectPublicUrl(rawInput: String): ResearchSnapshot = withContext(Dispatchers.IO) {
        val cleaned = rawInput.trim()
        val fullUrl = when {
            cleaned.startsWith("http://") || cleaned.startsWith("https://") -> cleaned
            else -> "https://$cleaned"
        }
        try {
            val url = URL(fullUrl)
            val domain = url.host
            val ips = try {
                InetAddress.getAllByName(domain).mapNotNull { it.hostAddress }.distinct()
            } catch (_: Exception) {
                emptyList()
            }

            val req = Request.Builder()
                .url(fullUrl)
                .header("User-Agent", "Bhabona-Ai-Research/1.1.0 (Ethical Public Metadata Inspector)")
                .build()

            client.newCall(req).execute().use { resp ->
                val interestingHeaders = listOf(
                    "server", "content-type", "strict-transport-security",
                    "content-security-policy", "x-frame-options",
                    "x-content-type-options", "referrer-policy", "cache-control", "x-powered-by"
                )
                val headersList = interestingHeaders.mapNotNull { key ->
                    resp.header(key)?.let { key to it }
                }
                val hasHsts = resp.header("strict-transport-security") != null
                val hasCsp = resp.header("content-security-policy") != null
                val hasXfo = resp.header("x-frame-options") != null
                val count = listOf(hasHsts, hasCsp, hasXfo).count { it }
                val secNote = "$count/3 core browser security headers present (HSTS, CSP, X-Frame-Options)."

                val bodyPreview = resp.body?.string().orEmpty().take(32_000)
                val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(bodyPreview)?.groupValues?.get(1)
                    ?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                val metaDesc = Regex(
                    "<meta[^>]+name=[\"']description[\"'][^>]+content=[\"'](.*?)[\"']",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
                ).find(bodyPreview)?.groupValues?.get(1)?.trim().orEmpty()

                ResearchSnapshot(
                    targetUrl = fullUrl,
                    domain = domain,
                    resolvedIps = ips,
                    httpStatus = resp.code,
                    pageTitle = title.ifBlank { "(No title tag)" },
                    metaDescription = metaDesc.ifBlank { "(No meta description found)" },
                    headers = headersList,
                    securityScoreNote = secNote
                )
            }
        } catch (e: Exception) {
            ResearchSnapshot(
                targetUrl = fullUrl,
                domain = cleaned,
                resolvedIps = emptyList(),
                httpStatus = 0,
                pageTitle = "",
                metaDescription = "",
                headers = emptyList(),
                securityScoreNote = "",
                error = e.localizedMessage ?: "Unable to inspect domain."
            )
        }
    }
}
