package app.fitnesscoach.progress;

import app.fitnesscoach.food.nutrition.TargetCalculator;
import app.fitnesscoach.member.Goal;
import java.math.BigDecimal;

/**
 * The weekly weight change each goal aims for, as % of body weight per week, and the band the weekly check-in
 * treats as on track.
 * <ul>
 *   <li>Fat loss at pace p (default 0.5%): on track from half of p to 1.5 times p, and never faster than 1%.</li>
 *   <li>Muscle gain: +0.1% to +0.5% a week, the usual lean-bulk band for trained lifters.</li>
 *   <li>Recomp and maintenance: within 0.25% either way; waist and strength tell the story.</li>
 * </ul>
 */
public final class GoalPace {

    public record Band(BigDecimal aimPct, BigDecimal minPct, BigDecimal maxPct) {
        public boolean below(BigDecimal ratePct) {
            return ratePct.compareTo(minPct) < 0;
        }

        public boolean above(BigDecimal ratePct) {
            return ratePct.compareTo(maxPct) > 0;
        }
    }

    private static final BigDecimal MAX_LOSS = new BigDecimal("-1.00");

    private GoalPace() {
    }

    /** @param pacePct the person's fat-loss pace setting (% per week), or null for the default */
    public static Band band(Goal goal, BigDecimal pacePct) {
        return switch (goal) {
            case FAT_LOSS -> {
                BigDecimal p = (pacePct == null ? TargetCalculator.DEFAULT_FAT_LOSS_PACE : pacePct.abs())
                        .max(new BigDecimal("0.25")).min(BigDecimal.ONE);
                BigDecimal fastest = p.multiply(new BigDecimal("1.5")).negate().max(MAX_LOSS);
                yield new Band(p.negate(), fastest, p.divide(BigDecimal.TWO).negate());
            }
            case MUSCLE_GAIN -> new Band(new BigDecimal("0.25"), new BigDecimal("0.10"), new BigDecimal("0.50"));
            case RECOMP, MAINTENANCE -> new Band(BigDecimal.ZERO, new BigDecimal("-0.25"), new BigDecimal("0.25"));
        };
    }
}
