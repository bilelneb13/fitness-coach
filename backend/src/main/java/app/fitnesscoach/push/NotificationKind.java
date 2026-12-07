package app.fitnesscoach.push;

/** The notifications the coach sends, in order of priority when the daily cap is reached. */
public enum NotificationKind {
    WEEKLY_CHECKIN,
    NEVER_MISS_TWICE,
    MORNING_PLAN,
    EVENING_NUDGE,
    /** Sent by "Send a test": never counts toward the cap. */
    TEST
}
