package app.fitnesscoach.training.session;

import java.time.LocalTime;

public enum DayPart {
    MORNING,
    AFTERNOON,
    EVENING;

    public static DayPart of(LocalTime time) {
        return time.getHour() < 12 ? MORNING : time.getHour() < 17 ? AFTERNOON : EVENING;
    }
}
