package app.fitnesscoach.training.session;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SetLogRepository extends JpaRepository<SetLog, UUID> {

    List<SetLog> findBySessionIdOrderByLoggedAt(UUID sessionId);

    /** Stands for "no machine noted" in the queries below. */
    UUID NO_MACHINE = new UUID(0, 0);

    /** Finished sessions (newest first) with working sets of this exercise on this machine, or NO_MACHINE. */
    @Query("""
            select s from WorkoutSession s
            where s.memberId = :memberId and s.finishedAt is not null
              and exists (select 1 from SetLog l where l.sessionId = s.id and l.exerciseId = :exerciseId
                          and l.type <> app.fitnesscoach.training.session.SetType.WARM_UP
                          and coalesce(l.machineId, :noMachine) = :machineId)
            order by s.date desc, s.finishedAt desc
            """)
    List<WorkoutSession> sessionsOnMachine(UUID memberId, String exerciseId, UUID machineId, UUID noMachine,
                                           Pageable page);

    /** This member's sets of one exercise in finished sessions, newest first. */
    @Query("""
            select l from SetLog l, WorkoutSession s
            where l.sessionId = s.id and s.memberId = :memberId and s.finishedAt is not null
              and l.exerciseId = :exerciseId
            order by s.date desc, s.finishedAt desc, l.loggedAt desc
            """)
    List<SetLog> newestSets(UUID memberId, String exerciseId, Pageable page);

    /** This member's sets of one exercise in the sessions finished before a moment. */
    @Query("""
            select l from SetLog l, WorkoutSession s
            where l.sessionId = s.id and s.memberId = :memberId and s.finishedAt < :before
              and l.exerciseId = :exerciseId
            """)
    List<SetLog> setsBefore(UUID memberId, String exerciseId, Instant before);

    /** Every working set in reps this member logged on a machine. */
    @Query("""
            select l from SetLog l, WorkoutSession s
            where l.sessionId = s.id and s.memberId = :memberId and l.machineId = :machineId
              and l.type <> app.fitnesscoach.training.session.SetType.WARM_UP
            """)
    List<SetLog> workingSetsOnMachine(UUID memberId, UUID machineId);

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

    /** Every working set in reps (no warm-ups, no timed holds) this member logged in finished sessions between two dates, for progress charts. */
    @Query("""
            select new app.fitnesscoach.training.session.DatedSet(s.id, s.date, s.timeSlot, l.exerciseId,
                   l.machineId, l.sides, l.weightKg, l.reps)
            from SetLog l, WorkoutSession s
            where l.sessionId = s.id and s.memberId = :memberId and s.finishedAt is not null
              and s.date between :from and :to and l.holdSeconds is null
              and l.type <> app.fitnesscoach.training.session.SetType.WARM_UP
            order by s.date, l.loggedAt
            """)
    List<DatedSet> datedSets(UUID memberId, LocalDate from, LocalDate to);
}
