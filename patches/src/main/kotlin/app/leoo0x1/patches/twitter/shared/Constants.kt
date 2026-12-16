package app.leoo0x1.patches.twitter.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    /**
     * X (formerly Twitter) 12.51.0-prod.01 for Android.
     *
     * The app ships as an APKM bundle (base APK plus ABI, density and language splits),
     * which the patcher merges. The version requires Android 10 (SDK 29).
     */
    val COMPATIBILITY_TWITTER = Compatibility(
        packageName = "com.twitter.android",
        name = "X (Twitter)",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x000000, // X black.
        targets = listOf(
            AppTarget(
                version = "12.51.0-prod.01",
                minSdk = 29
            )
        )
    )
}
