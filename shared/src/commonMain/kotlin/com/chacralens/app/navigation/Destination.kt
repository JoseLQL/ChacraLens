package com.chacralens.app.navigation

/** Every screen of the app (SPEC §2.2). */
sealed interface Destination {
    /** Screens reachable from the bottom bar / navigation rail. */
    enum class Tab : Destination { ANALYZE, HISTORY, ASSISTANT, GUIDE, SETTINGS }

    /** Treatment follow-ups, opened from the Analyze header. */
    data object FollowUps : Destination

    /** Diagnosis result, pushed on top of a tab. */
    data object Result : Destination

    /** Detail of one disease in the guide. */
    data class GuideDetail(val labelKey: String) : Destination
}
