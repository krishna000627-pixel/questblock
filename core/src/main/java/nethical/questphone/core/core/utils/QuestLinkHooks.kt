package nethical.questphone.core.core.utils

import android.content.Context

/**
 * Lightweight bridge linking QuestPhone (:questphone) and QuestBlock (:app)
 * without circular Gradle module dependencies.
 */
object QuestLinkHooks {
    @Volatile
    var isSyncingFromQuestBlock: Boolean = false

    @Volatile
    var onQuestPhoneCoinsDelta: ((delta: Int, reason: String) -> Unit)? = null

    @Volatile
    var onOpenQuestBlock: ((ctx: Context, route: String) -> Unit)? = null

    fun openQuestBlock(ctx: Context, route: String = "home") {
        onOpenQuestBlock?.invoke(ctx, route)
    }
}
