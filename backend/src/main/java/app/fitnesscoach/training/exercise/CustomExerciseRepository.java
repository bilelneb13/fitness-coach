package app.fitnesscoach.training.exercise;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomExerciseRepository extends JpaRepository<CustomExercise, String> {

    List<CustomExercise> findByHouseholdIdOrderByName(UUID householdId);
}
