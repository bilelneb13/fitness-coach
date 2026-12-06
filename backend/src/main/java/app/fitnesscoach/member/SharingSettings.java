package app.fitnesscoach.member;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** What this person shares with the rest of the household. Everything is off by default. */
@Embeddable
public class SharingSettings {

    @Column(name = "share_weight", nullable = false)
    private boolean weight = false;

    @Column(name = "share_measurements", nullable = false)
    private boolean measurements = false;

    public boolean isShared(BodyDataCategory category) {
        return switch (category) {
            case WEIGHT -> weight;
            case MEASUREMENTS -> measurements;
        };
    }

    public boolean isWeight() {
        return weight;
    }

    public void setWeight(boolean weight) {
        this.weight = weight;
    }

    public boolean isMeasurements() {
        return measurements;
    }

    public void setMeasurements(boolean measurements) {
        this.measurements = measurements;
    }
}
