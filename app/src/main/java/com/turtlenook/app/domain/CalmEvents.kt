package com.turtlenook.app.domain

/** What was logged: Calm Mode being opened, or one calming activity being used. */
enum class CalmEventKind { CALM_OPENED, ACTIVITY }

/** How an activity ended. Neither is "better": it only records what the child chose. */
enum class ActivityOutcome { DONE, SOMETHING_ELSE }
