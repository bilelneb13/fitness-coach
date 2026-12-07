package app.fitnesscoach.training.program;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** One person's training program: an ordered rotation of days, each with its exercise slots. */
@Entity
@Table(name = "programs")
public class Program {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProgramSource source;

    @Column(name = "template_key")
    private String templateKey;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "program", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ProgramDay> days = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Program() {
    }

    public Program(UUID memberId, String name, ProgramSource source, String templateKey) {
        this.memberId = memberId;
        this.name = name;
        this.source = source;
        this.templateKey = templateKey;
    }

    public ProgramDay addDay(String name, boolean cardioFinisher) {
        ProgramDay day = new ProgramDay(this, days.size(), name, cardioFinisher);
        days.add(day);
        return day;
    }

    public Optional<ProgramDay> day(UUID dayId) {
        return days.stream().filter(d -> d.getId().equals(dayId)).findFirst();
    }

    public Optional<ProgramSlot> slot(UUID slotId) {
        return days.stream().flatMap(d -> d.getSlots().stream()).filter(s -> s.getId().equals(slotId)).findFirst();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProgramSource getSource() {
        return source;
    }

    public String getTemplateKey() {
        return templateKey;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<ProgramDay> getDays() {
        return days;
    }
}
