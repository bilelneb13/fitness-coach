package app.fitnesscoach.training.session;

import java.util.List;

/**
 * Missing once is life; missing twice is the start of a new habit. After two misses in a row of a block,
 * the next session leads with it.
 */
public final class NeverMissTwice {

    public enum State { ON_TRACK, MISSED_ONCE, MISSED_TWICE }

    private NeverMissTwice() {
    }

    /** @param finishedNewestFirst finished sessions, newest first */
    public static State state(Block block, List<WorkoutSession> finishedNewestFirst) {
        List<BlockStatus> statuses = finishedNewestFirst.stream()
                .filter(s -> block == Block.MOBILITY || s.isCardioPlanned())
                .map(s -> block == Block.MOBILITY ? s.getMobilityStatus() : s.getCardioStatus())
                .limit(2)
                .toList();
        if (statuses.isEmpty() || counts(statuses.get(0))) {
            return State.ON_TRACK;
        }
        if (statuses.size() == 2 && !counts(statuses.get(1))) {
            return State.MISSED_TWICE;
        }
        return State.MISSED_ONCE;
    }

    private static boolean counts(BlockStatus status) {
        return status != null && status.counts();
    }
}
