package app.fitnesscoach.progress;

import app.fitnesscoach.training.session.TimeSlot;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Which training slot (fasted morning, after breakfast, evening) gives this person their best sessions.
 * <p>
 * Each lift's session estimates are compared with that lift's own trend line, so a comeback (getting stronger
 * every week) doesn't make whichever slot was used later look better. A session's score is the average of its
 * lifts' ratio to trend; a slot's score is the average of its sessions. The insight shows only with at least
 * {@value #MIN_SESSIONS_PER_SLOT} sessions in two slots or more, and calls a difference under
 * {@value #CLEAR_DIFFERENCE_PCT}% a tie.
 */
public final class SlotInsight {

    public static final int MIN_SESSIONS_PER_SLOT = 3;
    public static final double CLEAR_DIFFERENCE_PCT = 2.0;

    public record Session(UUID id, LocalDate date, TimeSlot slot) {
    }

    public record SlotScore(TimeSlot slot, int sessions, BigDecimal scorePct) {
    }

    /**
     * @param best          the best slot, null when there isn't enough data or it's a tie
     * @param differencePct how much better the best slot is than the next one, in %
     */
    public record Result(List<SlotScore> slots, TimeSlot best, BigDecimal differencePct, boolean enoughData) {
    }

    private SlotInsight() {
    }

    public static Result compute(List<Session> sessions, List<StrengthTrend.LiftSet> sets) {
        Map<UUID, Session> byId = new HashMap<>();
        sessions.forEach(s -> byId.put(s.id(), s));

        // Per lift: session bests, then each one's ratio to the lift's trend line.
        Map<String, List<StrengthTrend.LiftSet>> byLift = new HashMap<>();
        for (StrengthTrend.LiftSet s : sets) {
            if (byId.containsKey(s.sessionId())) {
                byLift.computeIfAbsent(s.exerciseId(), k -> new ArrayList<>()).add(s);
            }
        }
        Map<UUID, List<Double>> ratios = new HashMap<>();
        for (List<StrengthTrend.LiftSet> liftSets : byLift.values()) {
            Map<UUID, BigDecimal> bestBySession = new HashMap<>();
            for (StrengthTrend.LiftSet s : liftSets) {
                StrengthTrend.sessionBests(List.of(s)).forEach(p ->
                        bestBySession.merge(s.sessionId(), p.e1rmKg(), BigDecimal::max));
            }
            if (bestBySession.size() < 3) {
                continue;
            }
            List<DatedValue> values = bestBySession.entrySet().stream()
                    .map(e -> new DatedValue(byId.get(e.getKey()).date(), e.getValue().doubleValue()))
                    .sorted(Comparator.comparing(DatedValue::date)).toList();
            Optional<Regression.Line> line = Regression.fit(values);
            for (var e : bestBySession.entrySet()) {
                double expected = line.map(l -> l.at(byId.get(e.getKey()).date()))
                        .orElse(values.stream().mapToDouble(DatedValue::value).average().orElse(0));
                if (expected > 0) {
                    ratios.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(e.getValue().doubleValue() / expected);
                }
            }
        }

        Map<TimeSlot, List<Double>> bySlot = new EnumMap<>(TimeSlot.class);
        ratios.forEach((sessionId, list) -> bySlot.computeIfAbsent(byId.get(sessionId).slot(), k -> new ArrayList<>())
                .add(list.stream().mapToDouble(Double::doubleValue).average().orElse(1)));

        List<SlotScore> scores = new ArrayList<>();
        bySlot.forEach((slot, list) -> scores.add(new SlotScore(slot, list.size(),
                WeightTrend.round((list.stream().mapToDouble(Double::doubleValue).average().orElse(1) - 1) * 100, 1))));
        scores.sort(Comparator.comparing(SlotScore::scorePct).reversed());

        List<SlotScore> qualified = scores.stream().filter(s -> s.sessions() >= MIN_SESSIONS_PER_SLOT).toList();
        if (qualified.size() < 2) {
            return new Result(scores, null, null, false);
        }
        BigDecimal diff = qualified.get(0).scorePct().subtract(qualified.get(1).scorePct());
        TimeSlot best = diff.doubleValue() >= CLEAR_DIFFERENCE_PCT ? qualified.get(0).slot() : null;
        return new Result(scores, best, diff, true);
    }
}
