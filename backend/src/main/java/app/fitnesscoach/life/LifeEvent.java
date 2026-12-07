package app.fitnesscoach.life;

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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** An injury, illness or trip, with the temporary plan's inputs. Private to its owner. */
@Entity
@Table(name = "life_events")
public class LifeEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LifeEventKind kind;

    @Column(name = "started_on", nullable = false)
    private LocalDate startedOn;

    /** Planned last day (travel), or the day it was closed. */
    @Column(name = "ended_on")
    private LocalDate endedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "body_area")
    private BodyArea bodyArea;

    private Integer pain;

    @Enumerated(EnumType.STRING)
    @Column(name = "pain_type")
    private InjuryTriage.PainType painType;

    /** Comma-separated answer names (injury or illness questions). */
    @Column(nullable = false)
    private String answers = "";

    @Column(name = "red_flags", nullable = false)
    private String redFlags = "";

    private String note;

    @Column(name = "coach_note")
    private String coachNote;

    @Enumerated(EnumType.STRING)
    private TravelPlan.Gym gym;

    @Column(nullable = false)
    private boolean closed;

    @Column(name = "saved_kcal")
    private Integer savedKcal;

    @Column(name = "saved_protein")
    private Integer savedProtein;

    @Column(name = "saved_carbs")
    private Integer savedCarbs;

    @Column(name = "saved_fat")
    private Integer savedFat;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LifeEvent() {
    }

    public LifeEvent(UUID memberId, LifeEventKind kind, LocalDate startedOn) {
        this.memberId = memberId;
        this.kind = kind;
        this.startedOn = startedOn;
    }

    public boolean activeOn(LocalDate date) {
        return !closed && !startedOn.isAfter(date) && (endedOn == null || !endedOn.isBefore(date));
    }

    public void close(LocalDate today) {
        this.closed = true;
        this.endedOn = today;
    }

    public void injury(BodyArea area, int pain, InjuryTriage.PainType type, List<String> answers, List<String> flags) {
        this.bodyArea = area;
        this.pain = pain;
        this.painType = type;
        this.answers = String.join(",", answers);
        this.redFlags = String.join("|", flags);
    }

    public void illness(List<String> answers, List<String> flags) {
        this.answers = String.join(",", answers);
        this.redFlags = String.join("|", flags);
    }

    public void travel(TravelPlan.Gym gym, LocalDate until) {
        this.gym = gym;
        this.endedOn = until;
    }

    public void saveTargets(Integer kcal, Integer protein, Integer carbs, Integer fat) {
        this.savedKcal = kcal;
        this.savedProtein = protein;
        this.savedCarbs = carbs;
        this.savedFat = fat;
    }

    public UUID getId() {
        return id;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public LifeEventKind getKind() {
        return kind;
    }

    public LocalDate getStartedOn() {
        return startedOn;
    }

    public LocalDate getEndedOn() {
        return endedOn;
    }

    public boolean isClosed() {
        return closed;
    }

    public BodyArea getBodyArea() {
        return bodyArea;
    }

    public Integer getPain() {
        return pain;
    }

    public InjuryTriage.PainType getPainType() {
        return painType;
    }

    public List<String> getAnswers() {
        return answers.isBlank() ? List.of() : Arrays.asList(answers.split(","));
    }

    public List<String> getRedFlags() {
        return redFlags.isBlank() ? List.of() : Arrays.asList(redFlags.split("\\|"));
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getCoachNote() {
        return coachNote;
    }

    public void setCoachNote(String coachNote) {
        this.coachNote = coachNote;
    }

    public TravelPlan.Gym getGym() {
        return gym;
    }

    public Integer getSavedKcal() {
        return savedKcal;
    }

    public Integer getSavedProtein() {
        return savedProtein;
    }

    public Integer getSavedCarbs() {
        return savedCarbs;
    }

    public Integer getSavedFat() {
        return savedFat;
    }
}
