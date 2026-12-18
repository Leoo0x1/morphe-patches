package app.leoo0x1.patches.twitter.privacy

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * Permissions X requests for advertising, attribution and optional sensitive features
 * (contacts, calendar, coarse location, phone state, screen-capture detection, overlay,
 * promoted notifications and Privacy Sandbox).
 *
 * Core timeline, DMs, posting, media and push keep working. Features that need these
 * permissions either fail closed or ask to be re-enabled individually.
 */
private val REMOVED_PERMISSIONS = setOf(
    // Advertising ID, Privacy Sandbox and install attribution.
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
    "android.permission.POST_PROMOTED_NOTIFICATIONS",
    // Sensitive device data used by optional features.
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_CALENDAR",
    "android.permission.WRITE_CALENDAR",
    "android.permission.READ_PHONE_STATE",
    "android.permission.READ_BASIC_PHONE_STATE",
    // Screen capture detection and overlay capability.
    "android.permission.DETECT_SCREEN_CAPTURE",
    "android.permission.SYSTEM_ALERT_WINDOW",
)

@Suppress("unused")
val removePermissionsPatch = patch(
    name = "Remove privacy-invasive permissions",
    description = "Removes 13 permissions X only needs for advertising ID, Privacy " +
        "Sandbox, install attribution, promoted notifications, location, contacts, " +
        "calendar, phone state, screenshot detection and overlay access. Core timeline, " +
        "DMs, posting, media and push notifications keep working."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("uses-permission")
                .filter { it.attribute("android:name") in REMOVED_PERMISSIONS }
                .toList()
                .forEach { it.remove() }
        }
    }
}
