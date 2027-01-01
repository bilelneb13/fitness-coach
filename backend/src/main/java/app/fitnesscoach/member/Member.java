package app.fitnesscoach.member;

import app.fitnesscoach.household.Household;
import app.fitnesscoach.training.session.TimeSlot;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

/** One person in a household: their login and their profile. */
@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "household_id", nullable = false)
    private Household household;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Goal goal = Goal.MAINTENANCE;

    @Enumerated(EnumType.STRING)
    private Sex sex;

    @Column(name = "birth_year")
    private Integer birthYear;

    @Column(name = "height_cm")
    private BigDecimal heightCm;

    @Column(nullable = false)
    private String timezone = "Europe/Paris";

    @Enumerated(EnumType.STRING)
    @Column(name = "coach_tone", nullable = false)
    private CoachTone coachTone = CoachTone.SUPPORTIVE;

    @Embedded
    private SharingSettings sharing = new SharingSettings();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    // Training settings (Phase 2)

    @Enumerated(EnumType.STRING)
    @Column(name = "default_time_slot")
    private TimeSlot defaultTimeSlot;

    @Column(nullable = false)
    private LocalTime bedtime = LocalTime.of(23, 0);

    @Column(name = "takes_creatine", nullable = false)
    private boolean takesCreatine = true;

    @Column(name = "uses_caffeine", nullable = false)
    private boolean usesCaffeine = false;

    @Column(name = "daily_step_target", nullable = false)
    private int dailyStepTarget = 8000;

    // Progress and coaching (Phase 4)

    @Column(name = "goal_started_on", nullable = false)
    private LocalDate goalStartedOn = LocalDate.now();

    // Notifications (Phase 5)

    @Column(name = "notifications_on", nullable = false)
    private boolean notificationsOn = true;

    @Column(name = "quiet_start", nullable = false)
    private LocalTime quietStart = LocalTime.of(21, 30);

    @Column(name = "quiet_end", nullable = false)
    private LocalTime quietEnd = LocalTime.of(7, 30);

    @Column(name = "morning_push_at", nullable = false)
    private LocalTime morningPushAt = LocalTime.of(7, 45);

    @Column(name = "evening_push_at", nullable = false)
    private LocalTime eveningPushAt = LocalTime.of(20, 0);

    // First-run setup

    @Enumerated(EnumType.STRING)
    private Experience experience;

    /** How many days a week they want to train. */
    @Column(name = "training_days")
    private Integer trainingDays;

    @Column(name = "setup_done_at")
    private Instant setupDoneAt;

    protected Member() {
    }

    public Member(Household household, String email, String passwordHash, String displayName) {
        this.household = household;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }

    public boolean isInSameHouseholdAs(Member other) {
        return household.getId().equals(other.household.getId());
    }

    public UUID getId() {
        return id;
    }

    public Household getHousehold() {
        return household;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Goal getGoal() {
        return goal;
    }

    /** Changing the goal restarts its clock (used for the recomp review at 8-12 weeks). */
    public void setGoal(Goal goal) {
        if (this.goal != goal) {
            this.goalStartedOn = localToday();
        }
        this.goal = goal;
    }

    public Experience getExperience() {
        return experience;
    }

    public void setExperience(Experience experience) {
        this.experience = experience;
    }

    public Integer getTrainingDays() {
        return trainingDays;
    }

    public void setTrainingDays(Integer trainingDays) {
        this.trainingDays = trainingDays;
    }

    public void setDefaultTimeSlot(TimeSlot defaultTimeSlot) {
        this.defaultTimeSlot = defaultTimeSlot;
    }

    public boolean isSetupDone() {
        return setupDoneAt != null;
    }

    public void finishSetup() {
        if (setupDoneAt == null) {
            setupDoneAt = Instant.now();
        }
    }

    public boolean isNotificationsOn() {
        return notificationsOn;
    }

    public LocalTime getQuietStart() {
        return quietStart;
    }

    public LocalTime getQuietEnd() {
        return quietEnd;
    }

    public LocalTime getMorningPushAt() {
        return morningPushAt;
    }

    public LocalTime getEveningPushAt() {
        return eveningPushAt;
    }

    public void updateNotificationSettings(boolean on, LocalTime quietStart, LocalTime quietEnd, LocalTime morningAt,
                                           LocalTime eveningAt) {
        this.notificationsOn = on;
        this.quietStart = quietStart;
        this.quietEnd = quietEnd;
        this.morningPushAt = morningAt;
        this.eveningPushAt = eveningAt;
    }

    /** Now in this person's time zone. */
    public java.time.LocalDateTime localNow(java.time.Instant at) {
        try {
            return java.time.LocalDateTime.ofInstant(at, ZoneId.of(timezone));
        } catch (RuntimeException e) {
            return java.time.LocalDateTime.ofInstant(at, ZoneId.of("Europe/Paris"));
        }
    }

    public LocalDate getGoalStartedOn() {
        return goalStartedOn;
    }

    /** Today in this person's time zone. */
    public LocalDate localToday() {
        try {
            return LocalDate.now(ZoneId.of(timezone));
        } catch (RuntimeException e) {
            return LocalDate.now(ZoneId.of("Europe/Paris"));
        }
    }

    public Sex getSex() {
        return sex;
    }

    public void setSex(Sex sex) {
        this.sex = sex;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(BigDecimal heightCm) {
        this.heightCm = heightCm;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public CoachTone getCoachTone() {
        return coachTone;
    }

    public void setCoachTone(CoachTone coachTone) {
        this.coachTone = coachTone;
    }

    public SharingSettings getSharing() {
        return sharing;
    }

    public TimeSlot getDefaultTimeSlot() {
        return defaultTimeSlot;
    }

    public LocalTime getBedtime() {
        return bedtime;
    }

    public boolean isTakesCreatine() {
        return takesCreatine;
    }

    public boolean isUsesCaffeine() {
        return usesCaffeine;
    }

    public int getDailyStepTarget() {
        return dailyStepTarget;
    }

    public void updateTrainingSettings(TimeSlot defaultTimeSlot, LocalTime bedtime, boolean takesCreatine,
                                       boolean usesCaffeine, int dailyStepTarget) {
        this.defaultTimeSlot = defaultTimeSlot;
        this.bedtime = bedtime;
        this.takesCreatine = takesCreatine;
        this.usesCaffeine = usesCaffeine;
        this.dailyStepTarget = dailyStepTarget;
    }
}
