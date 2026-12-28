package app.leoo0x1.patches.twitter.privacy

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.leoo0x1.patches.twitter.shared.removePackageQueryRange
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * `InstalledAppsWorker` probes PackageManager for a hard-coded list of about 90
 * social, crypto, finance and AI apps, emits one `app_scheme_checker` Scribe event per
 * installed app and sends the result through the GraphQL mutation
 * `write_user_installed_apps`.
 *
 * The worker returns `Worker.Result.Success` immediately, so no scan or upload happens.
 * The 86 matching `<queries><package>` entries (com.whatsapp through
 * tv.twitch.android.app) are removed from the manifest so Android does not even expose
 * those packages to the app. Other `<queries>` entries used for deep links,
 * `com.android.vending` billing and GMS Cast stay.
 */
@Suppress("unused")
val disableInstalledAppInventoryPatch = patch(
    name = "Disable installed app inventory",
    description = "Stops X from scanning for ~90 social, crypto, finance and AI apps and " +
        "uploading the installed-app inventory to write_user_installed_apps. The 86 " +
        "matching package-visibility queries are removed so the packages are not visible " +
        "to the app at all."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        mutableMethod(
            "Lcom/x/promoted/InstalledAppsWorker;",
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

        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.removePackageQueryRange(
                "com.whatsapp",
                "tv.twitch.android.app"
            )
        }
    }
}
