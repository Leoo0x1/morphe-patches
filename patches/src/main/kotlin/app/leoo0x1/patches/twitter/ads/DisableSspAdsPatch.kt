package app.leoo0x1.patches.twitter.ads

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.disableFeatureSwitches
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.stubReturnValue
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch

/**
 * X bundles the Google SSP/GMA ad wrapper (`com.x.googlessp`) and the Google Mobile Ads
 * SDK. Even though the local `android_x_lite_ssp_ads_enabled` switch starts false, a
 * server refresh can enable it.
 *
 * The per-surface decision is forced to `Disabled`, the DSP and mock-ad flags return
 * false, and `DefaultMobileAdsInitializer` returns false before calling
 * `MobileAds.initialize`. The local SSP diagnostic/immersive/scribe feature-switch defaults
 * are also turned off.
 */
@Suppress("unused")
val disableSspAdsPatch = patch(
    name = "Disable Google SSP and GMA ads",
    description = "Forces X's Google SSP ad decision to Disabled, disables the DSP and " +
        "mock-ad flags, and skips MobileAds initialisation so no ad units are requested " +
        "even if the server changes the feature switch. Local SSP diagnostic, immersive " +
        "and paid-event/slot-fate scribe switches are turned off too."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        // SspAdsDecision.c: always Disabled.
        mutableMethod(
            "Lcom/x/googlessp/e1;",
            "c",
            "Lcom/x/models/timelines/u;"
        ).addInstructions(
            0,
            """
                sget-object v0, Lcom/x/googlessp/l0;->Disabled:Lcom/x/googlessp/l0;
                return-object v0
            """
        )

        // SspAdsDecision.d: no client-context DSP ads.
        mutableMethod("Lcom/x/googlessp/e1;", "d").stubReturnValue()

        // SspAdsDecision.f: no mock/debug ads.
        mutableMethod("Lcom/x/googlessp/e1;", "f").stubReturnValue()

        // DefaultMobileAdsInitializer.a: never initialise MobileAds.
        mutableMethod(
            "Lcom/x/googlessp/init/b;",
            "a",
            "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"
        ).addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
                return-object v0
            """
        )

        disableFeatureSwitches(
            "android_x_lite_ssp_ads_diagnostics_enabled",
            "ssp_ads_immersive",
            "ssp_ads_paid_event_scribe_enabled",
            "android_x_lite_ssp_ads_slot_fate_scribe_enabled"
        )
    }
}
