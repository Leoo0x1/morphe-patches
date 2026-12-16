package app.leoo0x1.patches.twitter.telemetry

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.stubVoid
import app.morphe.patcher.patch.patch

/**
 * ScribeUp (X Money subscriptions/payments) initialises the Datadog logs SDK with a
 * hard-coded production client token and sends job, event and error metadata to Datadog.
 *
 * `DatadogBootstrap.initialize` is made a no-op so the logger, upload worker and batch
 * storage are never created. `ScribeUpLog.log` and `logException` are stubbed as well,
 * because they would otherwise throw when the uninitialised logger is requested.
 */
@Suppress("unused")
val disableDatadogPatch = patch(
    name = "Disable Datadog logging in ScribeUp",
    description = "Stops ScribeUp (X Money) from initialising the Datadog logs SDK and makes " +
        "its log and exception helpers no-ops, so subscription and payment job details are " +
        "no longer sent to Datadog."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        mutableMethod(
            "Lio/scribeup/scribeupsdk/util/DatadogBootstrap;",
            "initialize",
            "Landroid/content/Context;",
            "Lio/scribeup/scribeupsdk/util/ScribeUpDDConfig;"
        ).stubVoid()

        val scribeUpLog = "Lio/scribeup/scribeupsdk/util/ScribeUpLog;"

        mutableMethod(
            scribeUpLog,
            "log",
            "Ljava/lang/String;",
            "Lio/scribeup/scribeupsdk/util/ScribeUpLog\$Level;",
            "Ljava/util/Map;",
            "Ljava/lang/String;"
        ).stubVoid()

        mutableMethod(
            scribeUpLog,
            "logException",
            "Ljava/lang/Throwable;",
            "Ljava/lang/String;",
            "Ljava/util/Map;",
            "Ljava/lang/String;"
        ).stubVoid()
    }
}
