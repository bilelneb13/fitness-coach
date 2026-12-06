package app.fitnesscoach.training.exercise;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The built-in catalog plus the household's custom exercises. */
@Service
public class ExerciseLibrary {

    private static final int MAX_ALTERNATIVES = 8;

    private final CustomExerciseRepository customs;

    public ExerciseLibrary(CustomExerciseRepository customs) {
        this.customs = customs;
    }

    @Transactional(readOnly = true)
    public List<Exercise> all(UUID householdId) {
        List<Exercise> all = new ArrayList<>(ExerciseCatalog.all());
        customs.findByHouseholdIdOrderByName(householdId).forEach(c -> all.add(c.toExercise()));
        return all;
    }

    @Transactional(readOnly = true)
    public Optional<Exercise> find(UUID householdId, String id) {
        Optional<Exercise> builtIn = ExerciseCatalog.find(id);
        if (builtIn.isPresent()) {
            return builtIn;
        }
        return customs.findById(id)
                .filter(c -> c.getHouseholdId().equals(householdId))
                .map(CustomExercise::toExercise);
    }

    public Exercise get(UUID householdId, String id) {
        return find(householdId, id).orElseThrow(() -> new NotFoundException("Unknown exercise " + id));
    }

    /** Exercises valid in this household, or a 400 naming the first unknown one. */
    public void requireKnown(UUID householdId, String id) {
        if (find(householdId, id).isEmpty()) {
            throw new BadRequestException("Unknown exercise " + id);
        }
    }

    /**
     * Alternatives for "machine busy or missing": same movement and muscle first, then same movement,
     * then same muscle. Within a group, other equipment comes first, since the usual reason is that
     * the equipment is taken.
     */
    @Transactional(readOnly = true)
    public List<Exercise> alternatives(UUID householdId, String id) {
        Exercise current = get(householdId, id);
        return all(householdId).stream()
                .filter(e -> !e.id().equals(current.id()))
                .filter(e -> e.pattern() == current.pattern() || e.primaryMuscle() == current.primaryMuscle())
                .sorted(Comparator
                        .comparingInt((Exercise e) -> group(current, e))
                        .thenComparing(e -> e.equipment() == current.equipment())
                        .thenComparing(e -> e.compound() != current.compound()))
                .limit(MAX_ALTERNATIVES)
                .toList();
    }

    private static int group(Exercise current, Exercise e) {
        boolean pattern = e.pattern() == current.pattern();
        boolean muscle = e.primaryMuscle() == current.primaryMuscle();
        if (pattern && muscle) {
            return 0;
        }
        return pattern ? 1 : 2;
    }

    @Transactional
    public Exercise createCustom(UUID householdId, String name, Muscle muscle, MovementPattern pattern,
                                 Equipment equipment) {
        return customs.save(new CustomExercise(householdId, name.trim(), muscle, pattern, equipment)).toExercise();
    }
}
