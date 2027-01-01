package app.fitnesscoach.training.exercise;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ExerciseGuidesTest {

    @Test
    void everyBuiltInExerciseHasStepsAndMistakesAndNoGuideIsOrphaned() {
        var ids = ExerciseCatalog.all().stream().map(Exercise::id).collect(Collectors.toSet());
        assertThat(ExerciseGuides.all().keySet()).isEqualTo(ids);
        assertThat(ExerciseGuides.all()).allSatisfy((id, g) -> {
            assertThat(g.steps()).as(id).hasSizeBetween(3, 5).doesNotHaveDuplicates();
            assertThat(g.mistakes()).as(id).hasSizeBetween(2, 4).doesNotHaveDuplicates();
        });
    }

    @Test
    void anExercisesOwnStepAndMistakeComeFirst() {
        var guide = ExerciseGuides.of("front-squat");
        assertThat(guide.steps().getFirst()).startsWith("Rest the bar on the front of your shoulders");
        assertThat(guide.mistakes().getFirst()).startsWith("Dropping your elbows");
        assertThat(ExerciseGuides.of("something-custom").steps()).isEmpty();
    }
}
