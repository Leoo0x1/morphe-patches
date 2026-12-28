package app.leoo0x1.patches.twitter.ads

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.disableFeatureSwitches
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch

/**
 * `PromotedContentLogger` drains the local promoted-ad queue and posts impression, click
 * and video-ad events to `/1.1/promoted_content/log.json` on api.x.com.
 *
 * The upload loop returns Unit immediately and the single-request sender returns false, so
 * no batch leaves the device. The local
 * `video_promoted_logging_content_log_enabled` switch default is also turned off.
 * First-party promoted posts still render; only their telemetry logging stops.
 */
@Suppress("unused")
val disablePromotedAdLoggingPatch = patch(
    name = "Disable promoted ad logging",
    description = "Stops PromotedContentLogger from draining its local queue or POSTing " +
        "promoted ad impressions, clicks and video events to promoted_content/log.json, " +
        "and turns off its local feature-switch default. First-party promoted posts still " +
        "render."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        // PromotedContentLogger.b(Continuation): end the upload loop with Unit.
        mutableMethod(
            "Lcom/x/promoted/r;",
            "b",
            "Lkotlin/coroutines/Continuation;"
        ).addInstructions(
            0,
            """
                sget-object v0, Lkotlin/Unit;->a:Lkotlin/Unit;
                return-object v0
            """
        )

        // PromotedContentLogger.d(PromotedContentEvent, Continuation): never POST, report failure.
        mutableMethod(
            "Lcom/x/promoted/r;",
            "d",
            "Lcom/x/promoted/e0;",
            "Lkotlin/coroutines/Continuation;"
        ).addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
                return-object v0
            """
        )

        disableFeatureSwitches("video_promoted_logging_content_log_enabled")
    }
}
