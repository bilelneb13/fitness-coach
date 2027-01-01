package app.fitnesscoach.training.exercise;

/**
 * The part of a muscle an exercise emphasises. Only parts with some evidence that an exercise choice matters are
 * listed (see docs/research/training-strategies.md, section 7). Parts that are muscles of their own, such as lats or
 * side delts, are in {@link Muscle}.
 */
public enum MusclePart {
    UPPER_CHEST,
    TRAPS,
    TRICEPS_LONG_HEAD,
    TRICEPS_OUTER_HEAD,
    RECTUS_FEMORIS,
    HAMSTRINGS_HINGE,
    HAMSTRINGS_CURL,
    SIDE_GLUTES,
    GASTROCNEMIUS,
    SOLEUS,
    OBLIQUES
}
