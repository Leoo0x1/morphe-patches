package app.leoo0x1.patches.twitter.telemetry

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml

/**
 * The manifest already disables Crashlytics collection and advertising-ID collection, but
 * Firebase Analytics, Performance and Sessions default to enabled.
 *
 * The SDKs read their collection flags from manifest meta-data, so explicit false values
 * are added next to the existing Crashlytics flag. FCM messaging and Firebase
 * Installations stay available for push notifications.
 */
private val DISABLED_FIREBASE_COLLECTION = listOf(
    "firebase_analytics_collection_enabled",
    "firebase_performance_collection_enabled",
    "firebase_sessions_enabled",
)

@Suppress("unused")
val disableFirebaseAnalyticsPatch = patch(
    name = "Disable Firebase Analytics, Performance and Sessions",
    description = "Adds false manifest collection flags for Firebase Analytics, Performance " +
        "and Sessions, matching the existing disabled Crashlytics flag. FCM push " +
        "notifications and Firebase Installations keep working."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.elements("application").firstOrNull()
                ?: throw PatchException("The APK has no application element.")

            fun hasMetadata(name: String) = application.elements("meta-data")
                .any { it.attribute("android:name") == name }

            DISABLED_FIREBASE_COLLECTION.forEach { name ->
                if (!hasMetadata(name)) {
                    application.appendChild("meta-data") {
                        setAttribute("android:name", name)
                        setAttribute("android:value", "false")
                    }
                }
            }
        }
    }
}
