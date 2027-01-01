package app.fitnesscoach.training;

import static app.fitnesscoach.training.exercise.Muscle.*;
import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseCatalog;
import app.fitnesscoach.training.routine.Area;
import app.fitnesscoach.training.routine.Drill;
import app.fitnesscoach.training.routine.DrillCatalog;
import app.fitnesscoach.training.routine.Phase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoutineTest {

    @Test
    void everyExerciseWithAPhotoHasBothFiles() {
        Path photos = Path.of("../frontend/public/exercises");
        assertThat(ExerciseCatalog.all()).filteredOn(Exercise::photo).isNotEmpty().allSatisfy(e -> {
            assertThat(Files.exists(photos.resolve(e.id() + "-0.webp"))).as(e.id()).isTrue();
            assertThat(Files.exists(photos.resolve(e.id() + "-1.webp"))).as(e.id()).isTrue();
        });
    }

    @Test
    void theAreaFollowsTheMusclesTrained() {
        assertThat(Area.of(List.of(CHEST, LATS, UPPER_BACK, FRONT_DELTS, TRICEPS))).isEqualTo(Area.UPPER);
        assertThat(Area.of(List.of(QUADS, HAMSTRINGS, GLUTES, CALVES, ABS))).isEqualTo(Area.LOWER);
        assertThat(Area.of(List.of(QUADS, HAMSTRINGS, GLUTES, CALVES, BICEPS))).isEqualTo(Area.LOWER);
        assertThat(Area.of(List.of(CHEST, CHEST, CHEST, TRICEPS))).isEqualTo(Area.CHEST);
        assertThat(Area.of(List.of(LATS, UPPER_BACK, LATS, BICEPS, BICEPS))).isEqualTo(Area.BACK);
        assertThat(Area.of(List.of(BICEPS, TRICEPS, FOREARMS))).isEqualTo(Area.ARMS);
        assertThat(Area.of(List.of(SIDE_DELTS, REAR_DELTS, FRONT_DELTS, TRICEPS))).isEqualTo(Area.SHOULDERS);
        assertThat(Area.of(List.of(QUADS, CHEST, LATS, HAMSTRINGS))).isEqualTo(Area.FULL_BODY);
        assertThat(Area.of(List.of())).isEqualTo(Area.FULL_BODY);
    }

    @Test
    void everySuggestedDrillExistsInTheRightPart() {
        for (Area area : Area.values()) {
            for (Phase phase : Phase.values()) {
                List<String> ids = DrillCatalog.suggested(area, phase);
                assertThat(ids).doesNotHaveDuplicates().hasSizeGreaterThan(phase.shortCount() - 1)
                        .allSatisfy(id -> assertThat(DrillCatalog.find(id).map(Drill::phase)).contains(phase));
            }
        }
    }

    @Test
    void everyDrillIsExplainedAndHasBothPhotos() {
        Path photos = Path.of("../frontend/public/drills");
        assertThat(DrillCatalog.all()).allSatisfy(d -> {
            assertThat(d.steps()).hasSizeGreaterThanOrEqualTo(3);
            assertThat(d.feel()).isNotBlank();
            assertThat(Files.exists(photos.resolve(d.id() + "-0.webp"))).as(d.id()).isTrue();
            assertThat(Files.exists(photos.resolve(d.id() + "-1.webp"))).as(d.id()).isTrue();
        });
    }
}
