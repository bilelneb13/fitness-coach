package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.session.Block;
import app.fitnesscoach.training.session.BlockStatus;
import app.fitnesscoach.training.session.NeverMissTwice;
import app.fitnesscoach.training.session.NeverMissTwice.State;
import app.fitnesscoach.training.session.TimeSlot;
import app.fitnesscoach.training.session.WorkoutSession;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NeverMissTwiceTest {

    private static WorkoutSession session(BlockStatus mobility, boolean cardioPlanned, BlockStatus cardio) {
        WorkoutSession s = new WorkoutSession(UUID.randomUUID(), null, "Day", LocalDate.now(), TimeSlot.EVENING,
                cardioPlanned, null);
        s.setMobilityStatus(mobility);
        s.setCardioStatus(cardio);
        return s;
    }

    @Test
    void noHistoryIsOnTrack() {
        assertThat(NeverMissTwice.state(Block.MOBILITY, List.of())).isEqualTo(State.ON_TRACK);
    }

    @Test
    void minimumVersionCountsAsDone() {
        var newestFirst = List.of(session(BlockStatus.MINIMUM, false, null), session(BlockStatus.SKIPPED, false, null));
        assertThat(NeverMissTwice.state(Block.MOBILITY, newestFirst)).isEqualTo(State.ON_TRACK);
    }

    @Test
    void oneMissThenTwo() {
        var once = List.of(session(BlockStatus.SKIPPED, false, null), session(BlockStatus.DONE, false, null));
        var twice = List.of(session(BlockStatus.SKIPPED, false, null), session(BlockStatus.SKIPPED, false, null));
        assertThat(NeverMissTwice.state(Block.MOBILITY, once)).isEqualTo(State.MISSED_ONCE);
        assertThat(NeverMissTwice.state(Block.MOBILITY, twice)).isEqualTo(State.MISSED_TWICE);
    }

    @Test
    void cardioOnlyCountsSessionsWhereItWasPlanned() {
        var newestFirst = List.of(
                session(BlockStatus.DONE, true, BlockStatus.SKIPPED),
                session(BlockStatus.DONE, false, null),
                session(BlockStatus.DONE, true, BlockStatus.SKIPPED));
        assertThat(NeverMissTwice.state(Block.CARDIO, newestFirst)).isEqualTo(State.MISSED_TWICE);
    }
}
