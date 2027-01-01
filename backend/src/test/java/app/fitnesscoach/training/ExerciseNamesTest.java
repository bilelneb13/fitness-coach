package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseCatalog;
import app.fitnesscoach.training.exercise.ExerciseNames;
import app.fitnesscoach.training.exercise.ExerciseNames.Confidence;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExerciseNamesTest {

    @ParameterizedTest
    @CsvSource({
            "Bench press, barbell-bench-press",
            "DB bench, dumbbell-bench-press",
            "Lat pull-downs, lat-pulldown",
            "Pull-ups, pull-up",
            "RDL, romanian-deadlift",
            "Lateral raises, dumbbell-lateral-raise",
            "T-bar row, t-bar-row",
            "Chin ups, chin-up",
            "Tricep pushdown, triceps-pushdown",
            "Hip thrusts, hip-thrust",
            "OHP, overhead-press",
    })
    void matchesCommonNamesExactly(String typed, String expectedId) {
        ExerciseNames.Match m = ExerciseNames.match(typed, ExerciseCatalog.all());
        assertThat(m.confidence()).isEqualTo(Confidence.EXACT);
        assertThat(m.exercise().id()).isEqualTo(expectedId);
    }

    /** Two exercises with the same typed name would make the import pick one of them silently. */
    @Test
    void noTwoExercisesShareAName() {
        Map<String, String> owner = new HashMap<>();
        for (Exercise e : ExerciseCatalog.all()) {
            Stream.concat(Stream.of(e.name()), e.aliases().stream()).forEach(name ->
                    assertThat(ExerciseNames.match(name, ExerciseCatalog.all()).exercise().id()).as(name).isEqualTo(e.id()));
            assertThat(owner.put(e.name().toLowerCase(Locale.ROOT), e.id())).as(e.name()).isNull();
        }
    }

    @Test
    void closeNamesAreGuesses() {
        ExerciseNames.Match m = ExerciseNames.match("Seated cable rows wide grip", ExerciseCatalog.all());
        assertThat(m.confidence()).isEqualTo(Confidence.GUESS);
        assertThat(m.exercise().id()).isEqualTo("wide-grip-cable-row");
    }

    @Test
    void unknownNamesAreNotForcedOntoSomething() {
        assertThat(ExerciseNames.match("Zercher carry", ExerciseCatalog.all()).confidence()).isEqualTo(Confidence.NONE);
    }
}
