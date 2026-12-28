package app.leoo0x1.patches.twitter.telemetry

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.stubVoid
import app.morphe.patcher.patch.patch

/**
 * `com.x.grok.xlite.chat.host.analytics.j.h` is the only non-noop Grok/Xlite analytics
 * sink. It routes events to X Scribe analytics and to the Xlite analytics coroutine that
 * posts to grok.com/_data/v1/analytics.
 *
 * Making it a no-op stops both Grok analytics paths without touching Grok chat itself,
 * which uses separate API and websocket endpoints.
 */
@Suppress("unused")
val disableGrokAnalyticsPatch = patch(
    name = "Disable Grok analytics",
    description = "Stops Grok and Xlite analytics events from being sent to X Scribe and " +
        "grok.com/_data/v1/analytics. Grok chat and voice continue to use their own API " +
        "and websocket paths."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        mutableMethod(
            "Lcom/x/grok/xlite/chat/host/analytics/j;",
            "h",
            "Ljava/lang/String;",
            "Ljava/util/Map;",
            "Ljava/lang/Double;"
        ).stubVoid()
    }
}
