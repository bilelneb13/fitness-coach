package app.fitnesscoach.training.program;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "program_days")
public class ProgramDay {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String name;

    @Column(name = "cardio_finisher", nullable = false)
    private boolean cardioFinisher;

    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ProgramSlot> slots = new ArrayList<>();

    protected ProgramDay() {
    }

    ProgramDay(Program program, int position, String name, boolean cardioFinisher) {
        this.program = program;
        this.position = position;
        this.name = name;
        this.cardioFinisher = cardioFinisher;
    }

    public ProgramSlot addSlot(String exerciseId, int sets, int repMin, int repMax, Integer restSeconds,
                               BigDecimal weightStepKg, String notes) {
        ProgramSlot slot = new ProgramSlot(this, slots.size(), exerciseId, sets, repMin, repMax, restSeconds,
                weightStepKg, notes);
        slots.add(slot);
        return slot;
    }

    public void renumberSlots() {
        for (int i = 0; i < slots.size(); i++) {
            slots.get(i).setPosition(i);
        }
    }

    public UUID getId() {
        return id;
    }

    public Program getProgram() {
        return program;
    }

    public int getPosition() {
        return position;
    }

    void setPosition(int position) {
        this.position = position;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isCardioFinisher() {
        return cardioFinisher;
    }

    public void setCardioFinisher(boolean cardioFinisher) {
        this.cardioFinisher = cardioFinisher;
    }

    public List<ProgramSlot> getSlots() {
        return slots;
    }
}
