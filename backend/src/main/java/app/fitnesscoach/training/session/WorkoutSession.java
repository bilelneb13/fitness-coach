package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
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

    @Column(name = "together_id")
    private UUID togetherId;

    @Enumerated(EnumType.STRING)
    @Column(name = "mobility_status")
    private BlockStatus mobilityStatus;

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

    public void setTimeSlot(TimeSlot timeSlot) {
        this.timeSlot = timeSlot;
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
