package app.fitnesscoach.progress;

import java.time.LocalDate;

/** A measurement on a day. */
public record DatedValue(LocalDate date, double value) {
}
