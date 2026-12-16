package app.leoo0x1.patches.twitter.ads

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.leoo0x1.patches.twitter.shared.mutableMethod
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch

/**
 * X delivers its own promoted posts, RTB image ads, promoted trends and promoted event
 * summaries inside normal GraphQL timeline payloads. They are ordinary timeline entries
 * marked with promoted metadata, so disabling the Google SSP/GMA SDK and the promoted
 * content logger does not remove them.
 *
 * `com.x.repositories.urt.i.a(...)` is the final filter applied to every URT timeline
 * before the items reach the UI. The patch filters the input list at the start of that
 * method, dropping any item for which `com.x.urt.scribing.i.H(o0)` reports promoted
 * metadata (post, event summary, trend and RTB image ad models), all RTB image ads, and
 * promoted user items (`UrtTimelineUser` with promoted metadata). The remaining items
 * run through the original spacing, dedup and filtering logic unchanged.
 */
@Suppress("unused")
val removePromotedAdsPatch = patch(
    name = "Remove promoted posts and ads",
    description = "Filters X's first-party promoted posts, RTB image ads, promoted trends " +
        "and promoted event summaries out of every timeline before they reach the UI. " +
        "Server-delivered ads are removed while normal timeline items keep working."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        mutableMethod(
            "Lcom/x/repositories/urt/i;",
            "a",
            "Ljava/util/List;",
            "Ljava/util/Set;",
            "Z",
            "Z",
            "I",
            "Lcom/x/memereply/g;",
            "Lcom/x/main/landing/b0;",
            "Z"
        ).addInstructions(
            0,
            """
                new-instance v0, Ljava/util/ArrayList;
                invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V
                move-object/from16 v1, p0
                invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;
                move-result-object v1
                :filter_loop
                invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z
                move-result v2
                if-eqz v2, :filter_done
                invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;
                move-result-object v2
                check-cast v2, Lcom/x/models/timelines/items/o0;
                invoke-static {v2}, Lcom/x/urt/scribing/i;->H(Lcom/x/models/timelines/items/o0;)Z
                move-result v3
                if-eqz v3, :check_extra
                goto :filter_skip
                :check_extra
                instance-of v4, v2, Lcom/x/models/timelines/items/q1;
                if-nez v4, :filter_skip
                instance-of v4, v2, Lcom/x/models/timelines/items/d2;
                if-eqz v4, :filter_add
                check-cast v2, Lcom/x/models/timelines/items/d2;
                iget-object v4, v2, Lcom/x/models/timelines/items/d2;->h:Lcom/x/models/ff;
                if-eqz v4, :filter_add
                goto :filter_skip
                :filter_add
                invoke-virtual {v0, v2}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
                :filter_skip
                goto :filter_loop
                :filter_done
                move-object/from16 p0, v0
            """
        )
    }
}
