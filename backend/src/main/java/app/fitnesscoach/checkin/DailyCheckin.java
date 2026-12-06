package app.fitnesscoach.checkin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** The morning tap: last night's sleep, plus the day's steps and supplement check-offs. Private to its owner. */
@Entity
@Table(name = "daily_checkins")
public class DailyCheckin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "checkin_date", nullable = false)
    private LocalDate date;

    @Column(name = "sleep_hours")
    private BigDecimal sleepHours;

    @Column(name = "sleep_quality")
    private Integer sleepQuality;

    private Integer steps;

    @Column(nullable = false)
    private boolean creatine;

    @Column(name = "caffeine_at")
    private LocalTime caffeineAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected DailyCheckin() {
    }

    public DailyCheckin(UUID memberId, LocalDate date) {
        this.memberId = memberId;
        this.date = date;
    }

    public void update(BigDecimal sleepHours, Integer sleepQuality, Integer steps, boolean creatine,
                       LocalTime caffeineAt) {
        this.sleepHours = sleepHours;
        this.sleepQuality = sleepQuality;
        this.steps = steps;
        this.creatine = creatine;
        this.caffeineAt = caffeineAt;
        this.updatedAt = Instant.now();
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getSleepHours() {
        return sleepHours;
    }

    public Integer getSleepQuality() {
        return sleepQuality;
    }

    public Integer getSteps() {
        return steps;
    }

    public boolean isCreatine() {
        return creatine;
    }

    public LocalTime getCaffeineAt() {
        return caffeineAt;
    }
}
