package app.leoo0x1.patches.twitter.features

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.forceBooleanCallResult
import app.leoo0x1.patches.twitter.shared.forceBooleanFieldTrue
import app.leoo0x1.patches.twitter.shared.forceFeatureSwitchFalse
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch

/**
 * Enables the download/save actions for every photo, video and GIF:
 *
 * - forces `isDownloadable` true in the photo (u4.g), video (x4.j) and GIF (r4.g) media
 *   constructors, so Save Photo / Save Video / Save GIF are shown even when the server
 *   says the media is not downloadable;
 * - bypasses the Premium gate on the video tab's Download Video action;
 * - saves photos with the 4096px original URL instead of `?name=large`;
 * - skips the Premium watermarked-video path in the post sheet, media viewer and video
 *   tab, so downloads use the plain DownloadManager path.
 *
 * DM and X Chat attachments use separate models and are not covered.
 */
@Suppress("unused")
val enableMediaDownloadsPatch = patch(
    name = "Enable media downloads",
    description = "Adds Save Photo / Save Video / Save GIF for all post, viewer and gallery " +
        "media by forcing isDownloadable true, downloads photos at 4096px instead of " +
        "?name=large, bypasses the Premium gate on the video tab's Download Video action " +
        "and skips the Premium watermarked-video path."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        // Photo media model (com.x.models.u4): force isDownloadable (field g) true.
        mutableMethod(
            "Lcom/x/models/u4;",
            "<init>",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "J",
            "J",
            "Lcom/x/models/media/f4;",
            "Z",
            "Ljava/util/List;",
            "Lcom/x/models/media/a2;",
            "Lcom/x/models/media/n2;",
            "Ljava/lang/String;",
            "Ljava/util/List;",
            "Ljava/lang/String;",
            "Lcom/x/models/media/c4;",
            "Z"
        ).forceBooleanFieldTrue("Lcom/x/models/u4;", "g")

        // Video media model (com.x.models.x4): force isDownloadable (field j) true.
        mutableMethod(
            "Lcom/x/models/x4;",
            "<init>",
            "Ljava/lang/String;",
            "J",
            "Lcom/x/models/u4;",
            "Lkotlinx/collections/immutable/d;",
            "Ljava/lang/String;",
            "Lcom/x/models/media/b;",
            "Lcom/x/models/media/f4;",
            "Lcom/x/models/i6;",
            "Z",
            "Ljava/util/List;",
            "Lcom/x/models/media/a2;",
            "Lcom/x/models/media/n2;",
            "Z",
            "Lcom/x/models/media/c4;",
            "Z"
        ).forceBooleanFieldTrue("Lcom/x/models/x4;", "j")

        // GIF media model (com.x.models.r4): force isDownloadable (field g) true.
        mutableMethod(
            "Lcom/x/models/r4;",
            "<init>",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Lkotlinx/collections/immutable/d;",
            "Lcom/x/models/media/b;",
            "Lcom/x/models/media/f4;",
            "Z",
            "Ljava/util/List;",
            "Lcom/x/models/media/a2;",
            "Lcom/x/models/media/n2;",
            "Ljava/lang/String;",
            "Lcom/x/models/media/c4;"
        ).forceBooleanFieldTrue("Lcom/x/models/r4;", "g")

        // Photo download URL: n.d(u4) -> n.c(u4), the 4096x4096 original.
        mutableMethod(
            "Lcom/x/media/imageloader/n;",
            "d",
            "Lcom/x/models/u4;"
        ).addInstructions(
            0,
            """
                invoke-static {p0}, Lcom/x/media/imageloader/n;->c(Lcom/x/models/u4;)Ljava/lang/String;
                move-result-object p0
                return-object p0
            """
        )

        // Post media sheet handler i6.m(b5, Continuation): use plain download path.
        mutableMethod(
            "Lcom/x/urt/items/post/i6;",
            "m",
            "Lcom/x/models/b5;",
            "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"
        ).forceFeatureSwitchFalse("subscriptions_watermarked_video_download_enabled")

        // Media viewer save handler k.A(Object): use plain download path.
        mutableMethod(
            "Lcom/x/jetfuel/v2/repository/k;",
            "A",
            "Ljava/lang/Object;"
        ).forceFeatureSwitchFalse("subscriptions_watermarked_video_download_enabled")

        // Video tab Download Video handler r0.h(t3, r1): bypass Premium gate and
        // skip the watermarked-video path.
        val videoTabDownload = mutableMethod(
            "Lcom/x/video/tab/r0;",
            "h",
            "Lcom/x/models/media/t3;",
            "Lcom/x/models/r1;"
        )
        videoTabDownload.forceBooleanCallResult(
            "Lcom/x/subscriptions/a0;",
            "f",
            true
        )
        videoTabDownload.forceFeatureSwitchFalse("subscriptions_watermarked_video_download_enabled")
    }
}
