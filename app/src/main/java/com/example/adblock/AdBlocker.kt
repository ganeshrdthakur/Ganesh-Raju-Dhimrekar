package com.example.adblock

import android.net.Uri

data class BlockedTracker(
    val id: Long = System.nanoTime(),
    val url: String,
    val domain: String,
    val category: TrackerCategory,
    val timestamp: Long = System.currentTimeMillis()
)

enum class TrackerCategory(val displayName: String) {
    ADVERTISING("Advertising Tracker"),
    ANALYTICS("Analytics & Metrics"),
    SOCIAL("Social Graph Tracker"),
    UTILITY("General Marketing Tracker")
}

object AdBlocker {
    private val AD_DOMAINS = hashSetOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com",
        "adnxs.com", "rubiconproject.com", "pubmatic.com", "adcolony.com",
        "applovin.com", "unityads.unity3d.com", "amazon-adsystem.com",
        "criteo.com", "outbrain.com", "taboola.com", "adsystem.com",
        "adsrvr.org", "smartadserver.com", "openx.net", "adform.net",
        "bidswitch.net", "indexww.com", "casalemedia.com", "adtech.de",
        "adthor.com", "adknowledge.com", "leadboltads.com", "popads.net",
        "propellerads.com", "mgid.com", "revcontent.com", "buyads.com",
        // Extended pop-up, redirect and video ad networks
        "popcash.net", "exoclick.com", "juicyads.com", "adsterra.com",
        "bidvertiser.com", "adcash.com", "clksite.com", "onclickads.net",
        "plugrush.com", "ero-advertising.com", "yandex.ru/clck", "popads.org"
    )

    private val ANALYTICS_DOMAINS = hashSetOf(
        "google-analytics.com", "flurry.com", "amplitude.com", "mixpanel.com",
        "scorecardresearch.com", "quantserve.com", "hotjar.com", "optimizely.com",
        "crashlytics.com", "firebaseinstallations.googleapis.com",
        "segment.io", "crazyegg.com", "statcounter.com", "chartbeat.com",
        "newrelic.com", "bugsnag.com", "sentry.io", "intercom.io",
        "fullstory.com", "logrocket.com"
    )

    private val SOCIAL_DOMAINS = hashSetOf(
        "facebook.net", "facebook.com/tr", "connect.facebook.net",
        "platform.twitter.com", "syndication.twitter.com",
        "linkedin.com/px", "snapchat.com/pixel", "pinterest.com/ct.js",
        "tiktok.com/pixel"
    )

    fun checkUrl(url: String): BlockedTracker? {
        val uri = try { Uri.parse(url) } catch (e: Exception) { return null }
        val host = uri.host?.lowercase() ?: return null

        // Exact or suffix matching
        for (domain in AD_DOMAINS) {
            if (host == domain || host.endsWith(".$domain")) {
                return BlockedTracker(url = url, domain = domain, category = TrackerCategory.ADVERTISING)
            }
        }
        for (domain in ANALYTICS_DOMAINS) {
            if (host == domain || host.endsWith(".$domain")) {
                return BlockedTracker(url = url, domain = domain, category = TrackerCategory.ANALYTICS)
            }
        }
        for (domain in SOCIAL_DOMAINS) {
            if (host == domain || host.endsWith(".$domain")) {
                return BlockedTracker(url = url, domain = domain, category = TrackerCategory.SOCIAL)
            }
        }

        // Broad string search heuristics for ad scripts / trackers
        val path = uri.path?.lowercase() ?: ""
        val query = uri.query?.lowercase() ?: ""
        
        if (host.contains("adsystem") || host.contains("telemetry") || 
            (host.startsWith("ads.") && !host.contains("google.com")) ||
            host.contains("tracker") || host.contains("analytics") || host.contains("pixel") ||
            path.contains("/ads/") || path.contains("/pixel") || path.contains("tracker") ||
            query.contains("utm_medium") || query.contains("clickid") || query.contains("gclid")) {
            return BlockedTracker(url = url, domain = host, category = TrackerCategory.UTILITY)
        }

        return null
    }
}
