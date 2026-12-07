package app.fitnesscoach.training.session;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SetLogRepository extends JpaRepository<SetLog, UUID> {

    List<SetLog> findBySessionIdOrderByLoggedAt(UUID sessionId);

    /** Sessions (newest first) in which this member did this exercise, finished ones only. */
    @Query("""
            select s from WorkoutSession s
            where s.memberId = :memberId and s.finishedAt is not null
              and exists (select 1 from SetLog l where l.sessionId = s.id and l.exerciseId = :exerciseId)
            order by s.date desc, s.finishedAt desc
            """)
    List<WorkoutSession> sessionsWithExercise(UUID memberId, String exerciseId, Pageable page);

    /** Sessions (newest first) in which this member logged sets in this program slot, any exercise. */
    @Query("""
            select s from WorkoutSession s
            where s.memberId = :memberId and s.finishedAt is not null
              and exists (select 1 from SetLog l where l.sessionId = s.id and l.slotId = :slotId)
            order by s.date desc, s.finishedAt desc
            """)
    List<WorkoutSession> sessionsWithSlot(UUID memberId, UUID slotId, Pageable page);

    List<SetLog> findBySessionIdAndExerciseIdOrderBySetNumber(UUID sessionId, String exerciseId);

    List<SetLog> findBySessionIdAndSlotIdOrderBySetNumber(UUID sessionId, UUID slotId);

    /** Every set this member logged in finished sessions between two dates, for progress charts. */
    @Query("""
            select new app.fitnesscoach.training.session.DatedSet(s.id, s.date, s.timeSlot, l.exerciseId,
                   l.weightKg, l.reps)
            from SetLog l, WorkoutSession s
            where l.sessionId = s.id and s.memberId = :memberId and s.finishedAt is not null
              and s.date between :from and :to
            order by s.date, l.loggedAt
            """)
    List<DatedSet> datedSets(UUID memberId, LocalDate from, LocalDate to);
}
