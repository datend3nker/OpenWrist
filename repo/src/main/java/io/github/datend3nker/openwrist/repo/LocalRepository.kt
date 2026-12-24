package io.github.datend3nker.openwrist.repo

import java.net.URI
import java.net.URISyntaxException

/**
 * Recognize local repository addresses without doing DNS on the UI thread.
 * An fdroid.link share URL carries the actual address in its fragment.
 */
fun isLocalRepository(address: String): Boolean {
    val uri = repositoryUri(address.trim())
    val target =
        if (uri?.host.equals("fdroid.link", ignoreCase = true)) {
            repositoryUri(uri?.rawFragment.orEmpty())
        } else {
            uri
        }
    val host = target?.host?.lowercase()?.trimEnd('.') ?: return false
    return host.endsWith(".local") || privateIpv4.matches(host) || privateIpv6.matches(host)
}

private fun repositoryUri(address: String): URI? =
    try {
        URI(if ("://" in address) address else "https://$address")
            .takeIf { it.scheme?.lowercase() in repositorySchemes }
    } catch (_: URISyntaxException) {
        null
    }

private val repositorySchemes = setOf("https", "http", "fdroidrepos", "fdroidrepo")

// URI validates the IP literal. Match only private and link-local ranges.
private val privateIpv4 = Regex("""(?:10\.\d+|172\.(?:1[6-9]|2\d|3[01])|192\.168|169\.254)\.\d+\.\d+""")
private val privateIpv6 = Regex("""\[(?:f[cd][0-9a-f]{2}|fe[89ab][0-9a-f]):.*]""")
