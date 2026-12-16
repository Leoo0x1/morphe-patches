package app.leoo0x1.patches.twitter.privacy

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.stubReturnValue
import app.leoo0x1.patches.twitter.shared.stubVoid
import app.morphe.patcher.patch.patch

/**
 * X configures the Castle device-fingerprinting SDK with a publishable key from its
 * feature-switch config and asks it for request tokens in Jetfuel/Grok webviews.
 *
 * Both `Castle.configure` overloads are made no-ops so the SDK never starts, and
 * `createRequestToken` returns null. Callers already handle a null token, so the
 * fingerprinting SDK neither collects signals nor sends requests.
 */
@Suppress("unused")
val disableCastlePatch = patch(
    name = "Disable Castle fingerprinting SDK",
    description = "Stops the Castle device-fingerprinting SDK from being configured and " +
        "makes createRequestToken return null, so no device signals or risk requests are " +
        "sent from X's Grok and Jetfuel webviews."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        val castleCompanion = "Lio/castle/Castle\$Companion;"

        mutableMethod(
            castleCompanion,
            "configure",
            "Landroid/app/Application;",
            "Lio/castle/Configuration;"
        ).stubVoid()

        mutableMethod(
            castleCompanion,
            "configure",
            "Landroid/app/Application;",
            "Ljava/lang/String;"
        ).stubVoid()

        mutableMethod(
            castleCompanion,
            "createRequestToken"
        ).stubReturnValue()
    }
}
