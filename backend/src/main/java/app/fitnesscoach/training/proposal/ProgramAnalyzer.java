package app.fitnesscoach.training.proposal;

import app.fitnesscoach.training.exercise.Equipment;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.MovementPattern;
import app.fitnesscoach.training.exercise.Muscle;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramDay;
import app.fitnesscoach.training.program.ProgramSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Deterministic program checks that turn into one-tap proposals: weekly volume per muscle, push/pull
 * balance, rep ranges that allow double progression, and stalled exercises. Volume counts one rotation
 * of the program as one week, a set fully for its primary muscle and as half a set for secondary muscles.
 */
public final class ProgramAnalyzer {

    /** A proposed change, before it is stored. */
    public record Candidate(String ruleKey, ChangeType changeType, String title, String rationale, UUID dayId,
                            UUID slotId, String exerciseId, Integer sets, Integer repMin, Integer repMax) {
    }

    /** Muscle groups checked for weekly volume, with the minimum hard sets below which we propose more. */
    enum Group {
        CHEST("Chest", 8, "machine-chest-press", Muscle.CHEST),
        BACK("Back", 8, "seated-cable-row", Muscle.LATS, Muscle.UPPER_BACK),
        QUADS("Quads", 8, "leg-extension", Muscle.QUADS),
        HAMSTRINGS("Hamstrings", 6, "seated-leg-curl", Muscle.HAMSTRINGS),
        GLUTES("Glutes", 4, "hip-thrust", Muscle.GLUTES),
        SIDE_DELTS("Side delts", 4, "cable-lateral-raise", Muscle.SIDE_DELTS),
        BICEPS("Biceps", 4, "incline-dumbbell-curl", Muscle.BICEPS),
        TRICEPS("Triceps", 4, "overhead-cable-extension", Muscle.TRICEPS),
        REAR_DELTS("Rear delts", 3, "reverse-pec-deck", Muscle.REAR_DELTS),
        CALVES("Calves", 3, "standing-calf-raise", Muscle.CALVES);

        final String label;
        final int minimum;
        final String preferredExercise;
        final Set<Muscle> muscles;

        Group(String label, int minimum, String preferredExercise, Muscle first, Muscle... rest) {
            this.label = label;
            this.minimum = minimum;
            this.preferredExercise = preferredExercise;
            this.muscles = EnumSet.of(first, rest);
        }
    }

    static final double MAXIMUM_WEEKLY_SETS = 22;
    static final double PUSH_PULL_MAX_RATIO = 1.5;

    private static final Set<MovementPattern> PUSH = EnumSet.of(MovementPattern.HORIZONTAL_PUSH,
            MovementPattern.VERTICAL_PUSH);
    private static final Set<MovementPattern> PULL = EnumSet.of(MovementPattern.HORIZONTAL_PULL,
            MovementPattern.VERTICAL_PULL);

    private final Program program;
    private final Function<String, Exercise> exercises;
    private final List<Exercise> library;

    private ProgramAnalyzer(Program program, Function<String, Exercise> exercises, List<Exercise> library) {
        this.program = program;
        this.exercises = exercises;
        this.library = library;
    }

    /**
     * @param stalledSlots slots whose exercise has not improved over its last three sessions
     */
    public static List<Candidate> analyze(Program program, Function<String, Exercise> exercises,
                                          List<Exercise> library, Set<UUID> stalledSlots) {
        return new ProgramAnalyzer(program, exercises, library).run(stalledSlots);
    }

    private List<Candidate> run(Set<UUID> stalledSlots) {
        List<Candidate> out = new ArrayList<>();
        for (Group g : Group.values()) {
            double volume = volume(g);
            if (volume < g.minimum) {
                addVolume(g, volume).ifPresent(out::add);
            } else if (volume > MAXIMUM_WEEKLY_SETS) {
                trimVolume(g, volume).ifPresent(out::add);
            }
        }
        pushPullBalance(out).ifPresent(out::add);
        for (ProgramSlot slot : slots()) {
            repRange(slot).ifPresent(out::add);
            if (slot.getId() != null && stalledSlots.contains(slot.getId())) {
                stalled(slot).ifPresent(out::add);
            }
        }
        return out;
    }

    // ---- Volume ----

    double volume(Group g) {
        double total = 0;
        for (ProgramSlot slot : slots()) {
            Exercise e = exercises.apply(slot.getExerciseId());
            if (e == null) {
                continue;
            }
            if (g.muscles.contains(e.primaryMuscle())) {
                total += slot.getSets();
            } else if (e.secondaryMuscles().stream().anyMatch(g.muscles::contains)) {
                total += slot.getSets() * 0.5;
            }
        }
        return total;
    }

    private Optional<Candidate> addVolume(Group g, double volume) {
        int missing = (int) Math.ceil(g.minimum - volume);
        String why = "%s gets about %s hard sets a week (secondary work counted as half). Most people keep growing "
                .formatted(g.label, fmt(volume))
                + "with about 10 or more; below %d usually leaves progress on the table.".formatted(g.minimum);
        // Prefer adding sets to an exercise already aimed at this muscle.
        Optional<ProgramSlot> direct = slots().stream()
                .filter(s -> primaryIn(s, g) && s.getSets() < 5)
                .min(Comparator.comparingInt(ProgramSlot::getSets));
        if (direct.isPresent() && missing <= 2) {
            ProgramSlot s = direct.get();
            int sets = s.getSets() + missing;
            return Optional.of(new Candidate("volume-low:" + g.name(), ChangeType.SET_SETS,
                    "More %s work: %s from %d to %d sets".formatted(g.label.toLowerCase(Locale.ROOT),
                            name(s), s.getSets(), sets),
                    why, s.getDay().getId(), s.getId(), null, sets, null, null));
        }
        Exercise pick = exerciseFor(g);
        if (pick == null) {
            return Optional.empty();
        }
        ProgramDay day = dayFor(pick);
        int sets = Math.max(2, Math.min(3, missing));
        int repMin = pick.compound() ? 8 : 10;
        int repMax = pick.compound() ? 12 : 15;
        return Optional.of(new Candidate("volume-low:" + g.name(), ChangeType.ADD_EXERCISE,
                "Add %s (%d × %d–%d) to %s".formatted(pick.name(), sets, repMin, repMax, day.getName()),
                why, day.getId(), null, pick.id(), sets, repMin, repMax));
    }

    private Optional<Candidate> trimVolume(Group g, double volume) {
        return slots().stream()
                .filter(s -> primaryIn(s, g) && s.getSets() > 2)
                .max(Comparator.comparingInt(ProgramSlot::getSets))
                .map(s -> new Candidate("volume-high:" + g.name(), ChangeType.SET_SETS,
                        "Trim %s: %s from %d to %d sets".formatted(g.label.toLowerCase(Locale.ROOT), name(s),
                                s.getSets(), s.getSets() - 1),
                        ("%s gets about %s hard sets a week. Past about 20, extra sets add little and eat into "
                                + "recovery for everything else.").formatted(g.label, fmt(volume)),
                        s.getDay().getId(), s.getId(), null, s.getSets() - 1, null, null));
    }

    // ---- Balance ----

    private Optional<Candidate> pushPullBalance(List<Candidate> already) {
        int push = 0;
        int pull = 0;
        for (ProgramSlot s : slots()) {
            Exercise e = exercises.apply(s.getExerciseId());
            if (e != null && PUSH.contains(e.pattern())) {
                push += s.getSets();
            } else if (e != null && PULL.contains(e.pattern())) {
                pull += s.getSets();
            }
        }
        boolean backAlreadyProposed = already.stream().anyMatch(c -> c.ruleKey().equals("volume-low:BACK"));
        if (backAlreadyProposed || push == 0 || push <= pull * PUSH_PULL_MAX_RATIO) {
            return Optional.empty();
        }
        String why = ("You do %d sets of pressing for %d of pulling. Keeping them closer to even protects the "
                + "shoulders and posture.").formatted(push, pull);
        Optional<ProgramSlot> row = slots().stream()
                .filter(s -> {
                    Exercise e = exercises.apply(s.getExerciseId());
                    return e != null && PULL.contains(e.pattern()) && s.getSets() < 5;
                })
                .min(Comparator.comparingInt(ProgramSlot::getSets));
        if (row.isPresent()) {
            ProgramSlot s = row.get();
            return Optional.of(new Candidate("balance:push-pull", ChangeType.SET_SETS,
                    "Balance pressing with pulling: %s from %d to %d sets".formatted(name(s), s.getSets(),
                            s.getSets() + 1),
                    why, s.getDay().getId(), s.getId(), null, s.getSets() + 1, null, null));
        }
        Exercise pick = exerciseFor(Group.BACK);
        ProgramDay day = dayFor(pick);
        return Optional.of(new Candidate("balance:push-pull", ChangeType.ADD_EXERCISE,
                "Balance pressing with pulling: add %s (3 × 8–12) to %s".formatted(pick.name(), day.getName()),
                why, day.getId(), null, pick.id(), 3, 8, 12));
    }

    // ---- Rep ranges ----

    private Optional<Candidate> repRange(ProgramSlot s) {
        Exercise e = exercises.apply(s.getExerciseId());
        boolean timedOrCarry = e != null && (e.pattern() == MovementPattern.CORE || e.pattern() == MovementPattern.CARRY);
        if (s.getRepMax() - s.getRepMin() >= 2 || timedOrCarry || s.getRepMin() > 20) {
            return Optional.empty();
        }
        int[] range = standardRange(s.getRepMin());
        return Optional.of(new Candidate("rep-range:" + s.getId(), ChangeType.SET_REP_RANGE,
                "%s: use a %d–%d rep range instead of %s".formatted(name(s), range[0], range[1],
                        s.getRepMin() == s.getRepMax() ? String.valueOf(s.getRepMin())
                                : s.getRepMin() + "–" + s.getRepMax()),
                "A range lets double progression work: add reps session by session, then add weight when every "
                        + "set reaches the top. With a fixed number, the only way forward is a bigger jump in weight.",
                s.getDay().getId(), s.getId(), null, null, range[0], range[1]));
    }

    static int[] standardRange(int reps) {
        if (reps <= 5) {
            return new int[] {4, 6};
        }
        if (reps <= 8) {
            return new int[] {6, 10};
        }
        if (reps <= 11) {
            return new int[] {8, 12};
        }
        if (reps <= 14) {
            return new int[] {10, 15};
        }
        return new int[] {15, 20};
    }

    // ---- Stalls ----

    private Optional<Candidate> stalled(ProgramSlot s) {
        Exercise current = exercises.apply(s.getExerciseId());
        if (current == null) {
            return Optional.empty();
        }
        Set<String> inProgram = new HashSet<>();
        slots().forEach(x -> inProgram.add(x.getExerciseId()));
        return library.stream()
                .filter(e -> !inProgram.contains(e.id()))
                .filter(e -> e.pattern() == current.pattern() && e.primaryMuscle() == current.primaryMuscle())
                .min(Comparator.comparing((Exercise e) -> e.equipment() == current.equipment())
                        .thenComparing(Exercise::custom))
                .map(alt -> new Candidate("stall:" + s.getId() + ":" + current.id(), ChangeType.SWAP_EXERCISE,
                        "%s has stalled: swap it for %s".formatted(current.name(), alt.name()),
                        "No progress on %s over the last three sessions. A close variation trains the same muscles "
                                .formatted(current.name())
                                + "with a fresh stimulus; your history for both exercises is kept.",
                        s.getDay().getId(), s.getId(), alt.id(), null, null, null));
    }

    // ---- Helpers ----

    private List<ProgramSlot> slots() {
        return program.getDays().stream().flatMap(d -> d.getSlots().stream()).toList();
    }

    private boolean primaryIn(ProgramSlot s, Group g) {
        Exercise e = exercises.apply(s.getExerciseId());
        return e != null && g.muscles.contains(e.primaryMuscle());
    }

    private String name(ProgramSlot s) {
        Exercise e = exercises.apply(s.getExerciseId());
        return e == null ? s.getExerciseId() : e.name();
    }

    /** The group's preferred exercise, or another one for it that is not in the program yet. */
    private Exercise exerciseFor(Group g) {
        Set<String> inProgram = new HashSet<>();
        slots().forEach(s -> inProgram.add(s.getExerciseId()));
        Optional<Exercise> preferred = library.stream()
                .filter(e -> e.id().equals(g.preferredExercise) && !inProgram.contains(e.id())).findFirst();
        return preferred.orElseGet(() -> library.stream()
                .filter(e -> !e.custom() && g.muscles.contains(e.primaryMuscle()) && !inProgram.contains(e.id()))
                .min(Comparator.comparing((Exercise e) -> e.equipment() != Equipment.MACHINE
                        && e.equipment() != Equipment.CABLE))
                .orElse(null));
    }

    /** The day that already trains the same body region most, or the shortest day. */
    private ProgramDay dayFor(Exercise e) {
        MovementPattern.Region region = e.pattern().region();
        return program.getDays().stream()
                .max(Comparator.comparingLong((ProgramDay d) -> d.getSlots().stream()
                                .map(s -> exercises.apply(s.getExerciseId()))
                                .filter(x -> x != null && x.pattern().region() == region).count())
                        .thenComparing(d -> -d.getSlots().size()))
                .orElseThrow();
    }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    /** Volume per group, exposed for tests and the program screen. */
    public static Map<String, Double> groupVolumes(Program program, Function<String, Exercise> exercises) {
        ProgramAnalyzer a = new ProgramAnalyzer(program, exercises, List.of());
        Map<String, Double> out = new java.util.LinkedHashMap<>();
        for (Group g : Group.values()) {
            out.put(g.label, a.volume(g));
        }
        return out;
    }
}
