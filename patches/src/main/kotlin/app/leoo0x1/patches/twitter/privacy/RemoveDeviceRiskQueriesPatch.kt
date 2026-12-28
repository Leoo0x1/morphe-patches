package app.leoo0x1.patches.twitter.privacy

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.removePackageQueryRange
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * The manifest declares 339 `<queries><package>` entries for VPN apps, GPS spoofers,
 * emulators and root managers (com.avg.android.vpn through com.formyhm.hideroot), used by
 * X's local device-risk probing.
 *
 * Removing them means Android's package visibility filter hides those packages from the
 * app entirely. Inline `<intent>` queries and the `com.android.vending` billing entry
 * stay. Tradeoff: X's local root/VPN/emulator detection sees none of these apps, so
 * Safety Center checks that rely on it may behave differently.
 */
@Suppress("unused")
val removeDeviceRiskQueriesPatch = patch(
    name = "Remove device-risk package queries",
    description = "Removes the 339 manifest package-visibility queries X uses to probe for " +
        "VPNs, GPS spoofers, emulators and root managers, so those packages are hidden " +
        "from the app. A real tradeoff: X's local root/VPN/emulator detection no longer " +
        "sees those packages.",
    default = false
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.removePackageQueryRange(
                "com.avg.android.vpn",
                "com.formyhm.hideroot"
            )
        }
    }
}
