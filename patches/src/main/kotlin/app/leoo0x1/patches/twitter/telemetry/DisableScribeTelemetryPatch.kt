package app.leoo0x1.patches.twitter.telemetry

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.SwitchValue
import app.leoo0x1.patches.twitter.shared.disableFeatureSwitches
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.patchFeatureSwitchValues
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch

/**
 * X's product telemetry is batched in a local Scribes SQLite database and uploaded by
 * `ScribesWorker.doWork` to `/1.1/jot/client_event` on api.x.com. The worker also carries
 * Perftown frame-health metrics and Xlite Scribe events.
 *
 * The worker returns `Worker.Result.Success` immediately, so no Scribe network upload is
 * made. The local feature-switch defaults for telemetry, Perftown sampling and session
 * logging are turned off as defense in depth (the server can refresh these switches, but
 * the worker patch cannot be overridden).
 */
@Suppress("unused")
val disableScribeTelemetryPatch = patch(
    name = "Disable X Scribe telemetry upload",
    description = "Stops X's own telemetry from being uploaded by returning Worker success " +
        "from ScribesWorker before any batch is sent to api.x.com/1.1/jot/client_event. " +
        "Local defaults for Scribe, Perftown sampling, control-tower probes and session " +
        "logging are also disabled."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        mutableMethod(
            "Lcom/x/scribing/workmanager/ScribesWorker;",
            "doWork",
            "Lkotlin/coroutines/Continuation;"
        ).addInstructions(
            0,
            """
                invoke-static {}, Landroidx/work/w;->a()Landroidx/work/v;
                move-result-object v0
                return-object v0
            """
        )

        disableFeatureSwitches(
            "x_lite_infra_control_tower_beacon_probes_enabled",
            "x_lite_infra_image_cache_telemetry_enabled",
            "x_lite_infra_session_energy_telemetry_enabled",
            "xlite_immersive_session_logging_enabled",
            "xlite_immersive_session_logging_v2_enabled",
            "android_scribe_device_status_audio_info_enabled",
            "android_scribe_device_status_low_power_mode_enabled",
            "android_scribe_linger_fair_view_time_enabled"
        )

        patchFeatureSwitchValues(
            SwitchValue("perftown_high_priority_sampling_rate", "10000.0", "0.0"),
            SwitchValue("perftown_low_priority_sampling_rate", "500.0", "0.0"),
            SwitchValue("perftown_very_low_priority_sampling_rate", "10.0", "0.0")
        )
    }
}
