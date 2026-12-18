package app.leoo0x1.patches.twitter.telemetry

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.replaceConstString
import app.leoo0x1.patches.twitter.shared.stubVoid
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * Braze is bundled as a marketing/in-app-message SDK, gated off by the
 * `subscriptions_braze_enabled` feature switch (default false, empty API key).
 *
 * The feature-switch lookup key is renamed at all three Braze call sites, so a
 * server-provided value can never be found and the SDK is never configured. The custom
 * event logger sink is stubbed as defense in depth, and all five Braze manifest
 * components are disabled.
 */
private val BRAZE_COMPONENTS = listOf(
    "activity" to "com.braze.ui.BrazeWebViewActivity",
    "activity" to "com.braze.ui.activities.ContentCardsActivity",
    "activity" to "com.braze.push.NotificationTrampolineActivity",
    "receiver" to "com.braze.push.BrazePushReceiver",
    "receiver" to "com.braze.BrazeFlushPushDeliveryReceiver",
)

@Suppress("unused")
val disableBrazePatch = patch(
    name = "Disable Braze SDK",
    description = "Prevents Braze from being configured even if the server enables its " +
        "feature switch by renaming the switch key at every call site, makes the custom " +
        "event logger a no-op, and disables the Braze WebView, Content Cards, push " +
        "trampoline and push receiver manifest components."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        // BrazeCustomEventLogger: no custom events.
        mutableMethod(
            "Lcom/x/braze/impl/b;",
            "a",
            "Ljava/lang/String;",
            "Ljava/util/Map;"
        ).stubVoid()

        // Rename the switch key so the lookup falls back to false everywhere.
        mutableMethod(
            "Lai/x/grok/bots/calls/impl/k1;",
            "emit",
            "Ljava/lang/Object;",
            "Lkotlin/coroutines/Continuation;"
        ).replaceConstString("subscriptions_braze_enabled", "subscriptions_braze_disabled")

        mutableMethod(
            "Lcom/x/quickpromote/g2;",
            "t",
            "Ljava/lang/String;"
        ).replaceConstString("subscriptions_braze_enabled", "subscriptions_braze_disabled")

        mutableMethod(
            "Lcom/x/braze/impl/a;",
            "a",
            "Lcom/x/braze/a;"
        ).replaceConstString("subscriptions_braze_enabled", "subscriptions_braze_disabled")

        resourceXml("AndroidManifest.xml").use { manifest ->
            BRAZE_COMPONENTS.forEach { (tag, name) ->
                manifest.elements(tag)
                    .filter { it.attribute("android:name") == name }
                    .toList()
                    .forEach { it.setAttribute("android:enabled", "false") }
            }
        }
    }
}
