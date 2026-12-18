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
 * promoted user items (`UrtTimelineUser` with promoted metadata). Timeline modules
 * (`UrtTimelineModule`, used for conversations and grouped entries) are filtered
 * recursively through their module items, and a module left empty is dropped. The
 * remaining items run through the original spacing, dedup and filtering logic unchanged.
 */
@Suppress("unused")
val removePromotedAdsPatch = patch(
    name = "Remove promoted posts and ads",
    description = "Filters X's first-party promoted posts, RTB image ads, promoted trends " +
        "and promoted event summaries out of every timeline, including items nested in " +
        "timeline modules, before they reach the UI. Server-delivered ads are removed " +
        "while normal timeline items keep working."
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
                if-nez v3, :filter_skip
                instance-of v3, v2, Lcom/x/models/timelines/items/q1;
                if-nez v3, :filter_skip
                instance-of v3, v2, Lcom/x/models/timelines/items/d2;
                if-eqz v3, :filter_check_module
                check-cast v2, Lcom/x/models/timelines/items/d2;
                iget-object v3, v2, Lcom/x/models/timelines/items/d2;->h:Lcom/x/models/ff;
                if-nez v3, :filter_skip
                goto :filter_add
                :filter_check_module
                instance-of v3, v2, Lcom/x/models/timelines/items/b1;
                if-eqz v3, :filter_add
                move-object v5, v2
                check-cast v5, Lcom/x/models/timelines/items/b1;
                iget-object v3, v5, Lcom/x/models/timelines/items/b1;->a:Ljava/util/List;
                new-instance v6, Ljava/util/ArrayList;
                invoke-direct {v6}, Ljava/util/ArrayList;-><init>()V
                invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;
                move-result-object v4
                :inner_loop
                invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z
                move-result v3
                if-eqz v3, :inner_done
                invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;
                move-result-object v3
                check-cast v3, Lcom/x/models/timelines/items/e1;
                iget-object v7, v3, Lcom/x/models/timelines/items/e1;->a:Lcom/x/models/timelines/items/o0;
                invoke-static {v7}, Lcom/x/urt/scribing/i;->H(Lcom/x/models/timelines/items/o0;)Z
                move-result v8
                if-nez v8, :inner_skip
                instance-of v8, v7, Lcom/x/models/timelines/items/q1;
                if-nez v8, :inner_skip
                instance-of v8, v7, Lcom/x/models/timelines/items/d2;
                if-eqz v8, :inner_keep
                check-cast v7, Lcom/x/models/timelines/items/d2;
                iget-object v8, v7, Lcom/x/models/timelines/items/d2;->h:Lcom/x/models/ff;
                if-nez v8, :inner_skip
                :inner_keep
                invoke-virtual {v6, v3}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
                goto :inner_loop
                :inner_skip
                goto :inner_loop
                :inner_done
                invoke-virtual {v6}, Ljava/util/ArrayList;->isEmpty()Z
                move-result v3
                if-nez v3, :filter_skip
                move-object v13, v5
                move-object v3, v6
                iget-object v4, v13, Lcom/x/models/timelines/items/b1;->b:Lcom/x/models/timelinemodule/v;
                iget-object v5, v13, Lcom/x/models/timelines/items/b1;->c:Lcom/x/models/timelinemodule/r;
                iget-object v6, v13, Lcom/x/models/timelines/items/b1;->d:Lcom/x/models/timelinemodule/n;
                iget-wide v7, v13, Lcom/x/models/timelines/items/b1;->e:J
                iget-object v9, v13, Lcom/x/models/timelines/items/b1;->f:Ljava/lang/String;
                iget-object v10, v13, Lcom/x/models/timelines/items/b1;->g:Lcom/x/models/y0;
                iget-object v11, v13, Lcom/x/models/timelines/items/b1;->h:Ljava/util/List;
                iget-object v12, v13, Lcom/x/models/timelines/items/b1;->i:Ljava/lang/String;
                new-instance v2, Lcom/x/models/timelines/items/b1;
                invoke-direct/range {v2 .. v12}, Lcom/x/models/timelines/items/b1;-><init>(Ljava/util/List;Lcom/x/models/timelinemodule/v;Lcom/x/models/timelinemodule/r;Lcom/x/models/timelinemodule/n;JLjava/lang/String;Lcom/x/models/y0;Ljava/util/List;Ljava/lang/String;)V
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
