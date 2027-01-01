package app.fitnesscoach.training.routine;

import app.fitnesscoach.common.BadRequestException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Each person's warm-up and stretching routine per area: the suggested one until they change it. */
@Service
public class RoutineService {

    /** @param custom true when the person changed it, so there is something to reset */
    public record RoutineView(List<Drill> drills, boolean custom) {
    }

    private final RoutineRepository routines;

    public RoutineService(RoutineRepository routines) {
        this.routines = routines;
    }

    @Transactional(readOnly = true)
    public RoutineView get(UUID memberId, Area area, Phase phase) {
        Optional<Routine> own = routines.findByMemberIdAndAreaAndPhase(memberId, area, phase);
        List<String> ids = own.map(Routine::getDrillIds).orElse(DrillCatalog.suggested(area, phase));
        return new RoutineView(ids.stream().map(DrillCatalog::find).flatMap(Optional::stream).toList(), own.isPresent());
    }

    @Transactional
    public RoutineView save(UUID memberId, Area area, Phase phase, List<String> drillIds) {
        if (new HashSet<>(drillIds).size() != drillIds.size()) {
            throw new BadRequestException("A drill can only be in the routine once");
        }
        for (String id : drillIds) {
            if (DrillCatalog.find(id).filter(d -> d.phase() == phase).isEmpty()) {
                throw new BadRequestException("Unknown drill: " + id);
            }
        }
        Routine routine = routines.findByMemberIdAndAreaAndPhase(memberId, area, phase)
                .orElseGet(() -> new Routine(memberId, area, phase));
        routine.setDrillIds(drillIds);
        routines.save(routine);
        return get(memberId, area, phase);
    }

    @Transactional
    public RoutineView reset(UUID memberId, Area area, Phase phase) {
        routines.findByMemberIdAndAreaAndPhase(memberId, area, phase).ifPresent(routines::delete);
        routines.flush();
        return get(memberId, area, phase);
    }
}
