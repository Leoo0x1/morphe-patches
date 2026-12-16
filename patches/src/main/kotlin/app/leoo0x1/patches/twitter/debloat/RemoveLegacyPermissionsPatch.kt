package app.leoo0x1.patches.twitter.debloat

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * Legacy storage and Bluetooth permissions guarded by maxSdkVersion, plus launcher badge
 * and alarm permissions that only matter to OEM launchers.
 *
 * On Android 10+ (minSdk 29) the app uses scoped storage and media permissions; these
 * declarations are leftovers from older Android versions and launcher integrations.
 */
private val LEGACY_PERMISSIONS = setOf(
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.BLUETOOTH",
    "com.sec.android.provider.badge.permission.READ",
    "com.sec.android.provider.badge.permission.WRITE",
    "com.oppo.launcher.permission.READ_SETTINGS",
    "com.oppo.launcher.permission.WRITE_SETTINGS",
    "com.android.alarm.permission.SET_ALARM",
)

@Suppress("unused")
val removeLegacyPermissionsPatch = patch(
    name = "Remove legacy permissions",
    description = "Removes eight legacy declarations: external storage read/write (already " +
        "capped at API 32/28), Bluetooth (capped at API 30), Samsung and OPPO launcher " +
        "badge/settings permissions and alarm scheduling. Nothing used on Android 10+."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("uses-permission")
                .filter { it.attribute("android:name") in LEGACY_PERMISSIONS }
                .toList()
                .forEach { it.remove() }
        }
    }
}
