package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseCatalog;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramDay;
import app.fitnesscoach.training.program.ProgramSource;
import app.fitnesscoach.training.program.ProgramTemplates;
import app.fitnesscoach.training.proposal.ChangeType;
import app.fitnesscoach.training.proposal.ProgramAnalyzer;
import app.fitnesscoach.training.proposal.ProgramAnalyzer.Candidate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class ProgramAnalyzerTest {

    private static final Function<String, Exercise> LOOKUP = id -> ExerciseCatalog.find(id).orElse(null);

    @ParameterizedTest
    @ValueSource(strings = {ProgramTemplates.UPPER_LOWER, ProgramTemplates.FULL_BODY, ProgramTemplates.PUSH_PULL_LEGS})
    void templatesPassEveryCheck(String key) {
        ProgramTemplates.Template t = ProgramTemplates.find(key).orElseThrow();
        Program p = new Program(UUID.randomUUID(), t.name(), ProgramSource.TEMPLATE, t.key());
        for (var d : t.days()) {
            ProgramDay day = p.addDay(d.name(), d.cardioFinisher());
            d.slots().forEach(s -> day.addSlot(s.exerciseId(), s.sets(), s.repMin(), s.repMax(), s.restSeconds(), null, null));
        }
        List<Candidate> found = ProgramAnalyzer.analyze(p, LOOKUP, ExerciseCatalog.all(), Set.of());
        assertThat(found).as("volumes %s", ProgramAnalyzer.groupVolumes(p, LOOKUP)).isEmpty();
    }

    @Test
    void templateExercisesAllExistInTheLibrary() {
        ProgramTemplates.all().forEach(t -> t.days().forEach(d -> d.slots().forEach(
                s -> assertThat(ExerciseCatalog.find(s.exerciseId())).as(s.exerciseId()).isPresent())));
    }

    @Test
    void pushHeavyProgramWithFixedRepsGetsProposals() {
        Program p = new Program(UUID.randomUUID(), "Bro split", ProgramSource.IMPORTED, null);
        ProgramDay chest = p.addDay("Chest", false);
        chest.addSlot("barbell-bench-press", 4, 8, 8, null, null, null);
        chest.addSlot("incline-dumbbell-press", 4, 8, 12, null, null, null);
        chest.addSlot("cable-fly", 3, 12, 15, null, null, null);
        chest.addSlot("dip", 3, 8, 12, null, null, null);
        ProgramDay arms = p.addDay("Shoulders and arms", false);
        arms.addSlot("overhead-press", 4, 6, 10, null, null, null);
        arms.addSlot("dumbbell-lateral-raise", 4, 12, 15, null, null, null);
        arms.addSlot("barbell-curl", 3, 8, 12, null, null, null);
        arms.addSlot("triceps-pushdown", 3, 10, 15, null, null, null);
        arms.addSlot("lat-pulldown", 2, 8, 12, null, null, null);
        ProgramDay legs = p.addDay("Legs", false);
        legs.addSlot("back-squat", 4, 6, 10, null, null, null);
        legs.addSlot("leg-press", 3, 10, 15, null, null, null);
        legs.addSlot("leg-extension", 3, 12, 15, null, null, null);

        List<Candidate> found = ProgramAnalyzer.analyze(p, LOOKUP, ExerciseCatalog.all(), Set.of());

        assertThat(found).extracting(Candidate::ruleKey).contains(
                "volume-low:BACK", "volume-low:HAMSTRINGS", "volume-low:CALVES");
        Candidate back = found.stream().filter(c -> c.ruleKey().equals("volume-low:BACK")).findFirst().orElseThrow();
        assertThat(back.changeType()).isEqualTo(ChangeType.ADD_EXERCISE);
        assertThat(back.exerciseId()).isEqualTo("seated-cable-row");

        Candidate hams = found.stream().filter(c -> c.ruleKey().equals("volume-low:HAMSTRINGS")).findFirst().orElseThrow();
        assertThat(hams.exerciseId()).isEqualTo("seated-leg-curl");
        assertThat(hams.dayId()).isEqualTo(legs.getId());

        Candidate reps = found.stream().filter(c -> c.changeType() == ChangeType.SET_REP_RANGE).findFirst().orElseThrow();
        assertThat(reps.repMin()).isEqualTo(6);
        assertThat(reps.repMax()).isEqualTo(10);
        // Back is already being fixed, so the push/pull rule stays quiet instead of doubling up.
        assertThat(found).extracting(Candidate::ruleKey).doesNotContain("balance:push-pull");
    }
}
