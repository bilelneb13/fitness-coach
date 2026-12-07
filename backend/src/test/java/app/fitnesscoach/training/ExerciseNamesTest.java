package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.exercise.ExerciseCatalog;
import app.fitnesscoach.training.exercise.ExerciseNames;
import app.fitnesscoach.training.exercise.ExerciseNames.Confidence;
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
            "T-bar row, chest-supported-row",
            "Tricep pushdown, triceps-pushdown",
            "Hip thrusts, hip-thrust",
            "OHP, overhead-press",
    })
    void matchesCommonNamesExactly(String typed, String expectedId) {
        ExerciseNames.Match m = ExerciseNames.match(typed, ExerciseCatalog.all());
        assertThat(m.confidence()).isEqualTo(Confidence.EXACT);
        assertThat(m.exercise().id()).isEqualTo(expectedId);
    }

    @Test
    void closeNamesAreGuesses() {
        ExerciseNames.Match m = ExerciseNames.match("Seated cable rows wide grip", ExerciseCatalog.all());
        assertThat(m.confidence()).isEqualTo(Confidence.GUESS);
        assertThat(m.exercise().id()).isEqualTo("seated-cable-row");
    }

    @Test
    void unknownNamesAreNotForcedOntoSomething() {
        assertThat(ExerciseNames.match("Zercher carry", ExerciseCatalog.all()).confidence()).isEqualTo(Confidence.NONE);
    }
}
