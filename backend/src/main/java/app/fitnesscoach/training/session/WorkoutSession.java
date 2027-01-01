package app.fitnesscoach.training.session;

import app.fitnesscoach.training.routine.Area;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One training session of one person: a program day done on a date, in a time slot. */
@Entity
@Table(name = "workout_sessions")
public class WorkoutSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "program_day_id")
    private UUID programDayId;

    @Column(name = "day_name", nullable = false)
    private String dayName;

    @Column(name = "session_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "time_slot", nullable = false)
    private TimeSlot timeSlot;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_meal")
    private LastMeal lastMeal;

    @Column(name = "together_id")
    private UUID togetherId;

    @Enumerated(EnumType.STRING)
    @Column(name = "mobility_status")
    private BlockStatus mobilityStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "stretching_status")
    private BlockStatus stretchingStatus;

    /** The area picked for the warm-up and stretches, or null to follow the exercises. */
    @Enumerated(EnumType.STRING)
    @Column(name = "routine_area")
    private Area routineArea;

    @ElementCollection
    @CollectionTable(name = "session_drills", joinColumns = @JoinColumn(name = "session_id"))
    @Column(name = "drill_id", nullable = false)
    private Set<String> drillsDone = new HashSet<>();

    @Column(name = "cardio_planned", nullable = false)
    private boolean cardioPlanned;

    @Enumerated(EnumType.STRING)
    @Column(name = "cardio_status")
    private BlockStatus cardioStatus;

    /** The block this session opens with, because it was missed twice in a row (never miss twice). */
    @Enumerated(EnumType.STRING)
    @Column(name = "lead_with")
    private Block leadWith;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected WorkoutSession() {
    }

    public WorkoutSession(UUID memberId, UUID programDayId, String dayName, LocalDate date, TimeSlot timeSlot,
                          boolean cardioPlanned, Block leadWith) {
        this.memberId = memberId;
        this.programDayId = programDayId;
        this.dayName = dayName;
        this.date = date;
        this.timeSlot = timeSlot;
        this.lastMeal = timeSlot == TimeSlot.FASTED_MORNING ? LastMeal.FASTED : null;
        this.cardioPlanned = cardioPlanned;
        this.leadWith = leadWith;
    }

    public boolean isFinished() {
        return finishedAt != null;
    }

    public void finish() {
        if (mobilityStatus == null) {
            mobilityStatus = BlockStatus.SKIPPED;
        }
        if (stretchingStatus == null) {
            stretchingStatus = BlockStatus.SKIPPED;
        }
        if (cardioPlanned && cardioStatus == null) {
            cardioStatus = BlockStatus.SKIPPED;
        }
        finishedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public UUID getProgramDayId() {
        return programDayId;
    }

    public String getDayName() {
        return dayName;
    }

    public LocalDate getDate() {
        return date;
    }

    public TimeSlot getTimeSlot() {
        return timeSlot;
    }

    public LastMeal getLastMeal() {
        return lastMeal;
    }

    /** The training time follows from the meal and the time of day, so the person answers one question. */
    public void setLastMeal(LastMeal lastMeal, DayPart part) {
        this.lastMeal = lastMeal;
        this.timeSlot = part != DayPart.MORNING ? TimeSlot.EVENING
                : lastMeal == LastMeal.FASTED ? TimeSlot.FASTED_MORNING : TimeSlot.AFTER_BREAKFAST;
    }

    public UUID getTogetherId() {
        return togetherId;
    }

    public void setTogetherId(UUID togetherId) {
        this.togetherId = togetherId;
    }

    public BlockStatus getMobilityStatus() {
        return mobilityStatus;
    }

    public void setMobilityStatus(BlockStatus mobilityStatus) {
        this.mobilityStatus = mobilityStatus;
    }

    public BlockStatus getStretchingStatus() {
        return stretchingStatus;
    }

    public void setStretchingStatus(BlockStatus stretchingStatus) {
        this.stretchingStatus = stretchingStatus;
    }

    public Area getRoutineArea() {
        return routineArea;
    }

    public void setRoutineArea(Area routineArea) {
        this.routineArea = routineArea;
    }

    public Set<String> getDrillsDone() {
        return drillsDone;
    }

    /** Replaces the ticks of one part of the workout: {@code ofPhase} are the drills that part can hold. */
    public void setDrillsDone(Collection<String> ofPhase, Collection<String> done) {
        drillsDone.removeAll(ofPhase);
        drillsDone.addAll(done);
    }

    public boolean isCardioPlanned() {
        return cardioPlanned;
    }

    public void setCardioPlanned(boolean cardioPlanned) {
        this.cardioPlanned = cardioPlanned;
    }

    public BlockStatus getCardioStatus() {
        return cardioStatus;
    }

    public void setCardioStatus(BlockStatus cardioStatus) {
        this.cardioStatus = cardioStatus;
    }

    public Block getLeadWith() {
        return leadWith;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
