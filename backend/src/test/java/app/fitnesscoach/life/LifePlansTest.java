package app.fitnesscoach.life;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseCatalog;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class LifePlansTest {

    private static final List<Exercise> PROGRAM = List.of(ExerciseCatalog.get("barbell-bench-press"),
            ExerciseCatalog.get("back-squat"), ExerciseCatalog.get("lat-pulldown"), ExerciseCatalog.get("leg-extension"));

    private static final Function<Exercise, List<Exercise>> ALTS = e -> switch (e.id()) {
        case "back-squat" -> List.of(ExerciseCatalog.get("front-squat"), ExerciseCatalog.get("leg-press"),
                ExerciseCatalog.get("hack-squat"));
        case "leg-extension" -> List.of();
        default -> List.of();
    };

    @Test
    void mildKneePainKeepsTrainingWithSwapsAndAGradedReturn() {
        var r = InjuryTriage.triage(BodyArea.KNEE, 3, InjuryTriage.PainType.DULL, Set.of(), PROGRAM, ALTS);
        assertThat(r.seeProfessional()).isFalse();
        assertThat(r.affected()).extracting(InjuryTriage.Affected::exerciseId)
                .containsExactly("back-squat", "leg-extension");
        // every squat variant loads the knee, so nothing is offered rather than a swap that hurts the same way
        assertThat(r.affected().getFirst().swaps()).isEmpty();
        assertThat(r.plan()).anyMatch(s -> s.contains("60%")).anyMatch(s -> s.contains("3/10"));
    }

    @Test
    void swapsAvoidTheAreaAndPreferMachines() {
        Function<Exercise, List<Exercise>> alts = e -> List.of(ExerciseCatalog.get("push-up"),
                ExerciseCatalog.get("dumbbell-bench-press"), ExerciseCatalog.get("machine-chest-press"));
        var r = InjuryTriage.triage(BodyArea.WRIST, 2, InjuryTriage.PainType.DULL, Set.of(),
                List.of(ExerciseCatalog.get("barbell-bench-press")), alts);
        // all three are horizontal pushes, which load the wrist: no swap
        assertThat(r.affected().getFirst().swaps()).isEmpty();

        var lowerBack = InjuryTriage.triage(BodyArea.LOWER_BACK, 2, InjuryTriage.PainType.DULL, Set.of(),
                List.of(ExerciseCatalog.get("back-squat")), e -> List.of(ExerciseCatalog.get("leg-extension"),
                        ExerciseCatalog.get("leg-press"), ExerciseCatalog.get("hack-squat")));
        assertThat(lowerBack.affected().getFirst().swaps()).containsExactly("Leg extension");
    }

    @Test
    void redFlagsSendToAProfessionalWithoutWorkarounds() {
        assertThat(InjuryTriage.redFlags(7, InjuryTriage.PainType.DULL, Set.of())).containsExactly("Pain of 7/10");
        assertThat(InjuryTriage.redFlags(6, InjuryTriage.PainType.DULL, Set.of(InjuryTriage.Answer.TRAUMA))).isEmpty();
        assertThat(InjuryTriage.redFlags(2, InjuryTriage.PainType.DULL,
                Set.of(InjuryTriage.Answer.TRAUMA, InjuryTriage.Answer.SWELLING))).hasSize(1);
        var r = InjuryTriage.triage(BodyArea.KNEE, 4, InjuryTriage.PainType.SHARP,
                Set.of(InjuryTriage.Answer.NUMBNESS), PROGRAM, ALTS);
        assertThat(r.seeProfessional()).isTrue();
        assertThat(r.redFlags()).containsExactly("Sharp pain", "Numbness, tingling or weakness");
        assertThat(r.affected()).allMatch(a -> a.swaps().isEmpty());
        assertThat(r.plan().getFirst()).startsWith("See a doctor or physio");
        assertThat(r.plan()).noneMatch(s -> s.contains("60%"));
    }

    @Test
    void illnessNeckCheck() {
        var cold = IllnessPlan.plan(Set.of(IllnessPlan.Answer.ABOVE_NECK));
        assertThat(cold.lightSessionOk()).isTrue();
        assertThat(cold.seeDoctor()).isFalse();
        var fever = IllnessPlan.plan(Set.of(IllnessPlan.Answer.ABOVE_NECK, IllnessPlan.Answer.FEVER));
        assertThat(fever.lightSessionOk()).isFalse();
        assertThat(fever.plan()).anyMatch(s -> s.contains("Training is paused"));
        var breathing = IllnessPlan.plan(Set.of(IllnessPlan.Answer.BREATHING));
        assertThat(breathing.seeDoctor()).isTrue();
        assertThat(breathing.plan().getFirst()).startsWith("See a doctor");
        assertThat(IllnessPlan.plan(Set.of(IllnessPlan.Answer.STOMACH)).plan()).anyMatch(s -> s.contains("salt"));
    }

    @Test
    void travelPlanFitsTheGym() {
        var full = TravelPlan.plan(TravelPlan.Gym.FULL, List.of("Bench press", "Row"), 8000, true);
        assertThat(full).anyMatch(s -> s.contains("Bench press, Row, 2 sets each"))
                .anyMatch(s -> s.contains("maintenance")).anyMatch(s -> s.contains("8,000"));
        assertThat(TravelPlan.plan(TravelPlan.Gym.NONE, List.of(), 6000, false))
                .anyMatch(s -> s.contains("push-ups")).noneMatch(s -> s.contains("deficit"));
    }
}
