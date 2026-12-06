package app.fitnesscoach.checkin;

import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sleep, steps and supplements. Only the owner reads or writes them. */
@Service
public class CheckinService {

    private static final int STREAK_LOOKBACK_DAYS = 400;

    private final DailyCheckinRepository checkins;
    private final TrainingMembers members;

    public CheckinService(DailyCheckinRepository checkins, TrainingMembers members) {
        this.checkins = checkins;
        this.members = members;
    }

    public record CheckinView(LocalDate date, BigDecimal sleepHours, Integer sleepQuality, Integer steps,
                              int stepTarget, boolean creatine, int creatineStreak, LocalTime caffeineAt,
                              String caffeineWarning, boolean takesCreatine, boolean usesCaffeine) {
    }

    public record CheckinUpdate(BigDecimal sleepHours, Integer sleepQuality, Integer steps, boolean creatine,
                                LocalTime caffeineAt) {
    }

    @Transactional(readOnly = true)
    public CheckinView get(UUID memberId, LocalDate date) {
        Member me = members.get(memberId);
        DailyCheckin c = checkins.findByMemberIdAndDate(memberId, date).orElse(new DailyCheckin(memberId, date));
        return view(me, c);
    }

    @Transactional
    public CheckinView upsert(UUID memberId, LocalDate date, CheckinUpdate update) {
        Member me = members.get(memberId);
        DailyCheckin c = checkins.findByMemberIdAndDate(memberId, date)
                .orElseGet(() -> new DailyCheckin(memberId, date));
        c.update(update.sleepHours(), update.sleepQuality(), update.steps(), update.creatine(), update.caffeineAt());
        checkins.save(c);
        return view(me, c);
    }

    private CheckinView view(Member me, DailyCheckin c) {
        Set<LocalDate> creatineDays = checkins
                .findByMemberIdAndDateBetweenOrderByDateDesc(me.getId(), c.getDate().minusDays(STREAK_LOOKBACK_DAYS),
                        c.getDate())
                .stream().filter(DailyCheckin::isCreatine).map(DailyCheckin::getDate).collect(Collectors.toSet());
        if (c.isCreatine()) {
            creatineDays.add(c.getDate());
        } else {
            creatineDays.remove(c.getDate());
        }
        String warning = c.getCaffeineAt() != null && SupplementRules.caffeineTooLate(c.getCaffeineAt(), me.getBedtime())
                ? "That is less than 8 hours before your bedtime (%s). It can cut deep sleep even if you fall asleep fine."
                        .formatted(me.getBedtime())
                : null;
        return new CheckinView(c.getDate(), c.getSleepHours(), c.getSleepQuality(), c.getSteps(),
                me.getDailyStepTarget(), c.isCreatine(), SupplementRules.creatineStreak(creatineDays, c.getDate()),
                c.getCaffeineAt(), warning, me.isTakesCreatine(), me.isUsesCaffeine());
    }
}
