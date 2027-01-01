package app.fitnesscoach.training.program;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.exercise.ExerciseNames;
import app.fitnesscoach.training.program.ProgramTemplates.Template;
import app.fitnesscoach.training.program.ProgramViews.DayInput;
import app.fitnesscoach.training.program.ProgramViews.DayView;
import app.fitnesscoach.training.program.ProgramViews.ImportDay;
import app.fitnesscoach.training.program.ProgramViews.ImportLine;
import app.fitnesscoach.training.program.ProgramViews.ImportPreview;
import app.fitnesscoach.training.program.ProgramViews.ProgramInput;
import app.fitnesscoach.training.program.ProgramViews.ProgramView;
import app.fitnesscoach.training.program.ProgramViews.SlotInput;
import app.fitnesscoach.training.program.ProgramViews.SlotView;
import app.fitnesscoach.training.program.ProgramViews.TemplateDayView;
import app.fitnesscoach.training.program.ProgramViews.RecommendationView;
import app.fitnesscoach.training.program.ProgramViews.TemplateView;
import app.fitnesscoach.training.exercise.ExerciseCatalog;
import app.fitnesscoach.training.proposal.ProgramAnalyzer;
import app.fitnesscoach.training.proposal.ProposalRepository;
import app.fitnesscoach.training.proposal.ProposalStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Each person's own program. Only its owner can read or change it. */
@Service
public class ProgramService {

    private final ProgramRepository programs;
    private final ProposalRepository proposals;
    private final ExerciseLibrary library;
    private final TrainingMembers members;

    public ProgramService(ProgramRepository programs, ProposalRepository proposals, ExerciseLibrary library,
                          TrainingMembers members) {
        this.programs = programs;
        this.proposals = proposals;
        this.library = library;
        this.members = members;
    }

    public List<TemplateView> templates() {
        return ProgramTemplates.all().stream()
                .map(t -> new TemplateView(t.key(), t.name(), t.description(), t.daysPerWeek(),
                        t.days().stream().map(d -> new TemplateDayView(d.name(), d.cardioFinisher(),
                                d.slots().stream().map(s -> ExerciseCatalog.get(s.exerciseId())).toList()))
                                .toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecommendationView recommendation(UUID memberId) {
        Member me = members.get(memberId);
        ProgramTemplates.Recommendation r = ProgramTemplates.recommend(me.getExperience(), me.getTrainingDays());
        return new RecommendationView(r.templateKey(), r.reason());
    }

    @Transactional(readOnly = true)
    public Optional<ProgramView> active(UUID memberId) {
        Member me = members.get(memberId);
        return programs.findByMemberIdAndActiveTrue(memberId).map(p -> view(me, p));
    }

    @Transactional(readOnly = true)
    public Optional<Program> activeProgram(UUID memberId) {
        return programs.findByMemberIdAndActiveTrue(memberId);
    }

    @Transactional
    public ProgramView adoptTemplate(UUID memberId, String key) {
        Member me = members.get(memberId);
        Template template = ProgramTemplates.find(key)
                .orElseThrow(() -> new BadRequestException("Unknown template " + key));
        deactivateCurrent(memberId);
        Program program = new Program(memberId, template.name(), ProgramSource.TEMPLATE, template.key());
        for (ProgramTemplates.DayTemplate d : template.days()) {
            ProgramDay day = program.addDay(d.name(), d.cardioFinisher());
            for (ProgramTemplates.SlotTemplate s : d.slots()) {
                day.addSlot(s.exerciseId(), s.sets(), s.repMin(), s.repMax(), s.restSeconds(), null, null);
            }
        }
        return view(me, programs.save(program));
    }

    /** Saves an imported (typed or pasted) program as the new active one. */
    @Transactional
    public ProgramView createImported(UUID memberId, ProgramInput input) {
        Member me = members.get(memberId);
        validate(me, input);
        deactivateCurrent(memberId);
        Program program = new Program(memberId, input.name().trim(), ProgramSource.IMPORTED, null);
        for (DayInput d : input.days()) {
            ProgramDay day = program.addDay(d.name().trim(), d.cardio());
            for (SlotInput s : d.slots()) {
                day.addSlot(s.exerciseId(), s.sets(), s.repMin(), s.repMax(), s.restSeconds(), s.weightStepKg(),
                        blankToNull(s.notes()));
            }
        }
        return view(me, programs.save(program));
    }

    /**
     * Replaces the program's structure. Days and slots sent with their id keep it (and so keep their history);
     * ones without an id are new; ones left out are removed.
     */
    @Transactional
    public ProgramView update(UUID memberId, UUID programId, ProgramInput input) {
        Member me = members.get(memberId);
        Program program = owned(memberId, programId);
        validate(me, input);
        program.setName(input.name().trim());

        Map<UUID, ProgramDay> existingDays = new HashMap<>();
        program.getDays().forEach(d -> existingDays.put(d.getId(), d));
        List<ProgramDay> kept = new ArrayList<>();
        List<DayInput> newDays = new ArrayList<>();
        Map<ProgramDay, Integer> positions = new LinkedHashMap<>();
        for (int i = 0; i < input.days().size(); i++) {
            DayInput d = input.days().get(i);
            ProgramDay day = d.id() == null ? null : existingDays.get(d.id());
            if (day == null) {
                newDays.add(d);
                continue;
            }
            day.setName(d.name().trim());
            day.setCardioFinisher(d.cardio());
            mergeSlots(day, d.slots());
            kept.add(day);
            positions.put(day, i);
        }
        program.getDays().removeIf(d -> !kept.contains(d));
        for (int i = 0; i < input.days().size(); i++) {
            DayInput d = input.days().get(i);
            if (newDays.contains(d)) {
                ProgramDay day = program.addDay(d.name().trim(), d.cardio());
                d.slots().forEach(s -> day.addSlot(s.exerciseId(), s.sets(), s.repMin(), s.repMax(),
                        s.restSeconds(), s.weightStepKg(), blankToNull(s.notes())));
                positions.put(day, i);
            }
        }
        positions.forEach(ProgramDay::setPosition);
        program.getDays().sort(Comparator.comparingInt(ProgramDay::getPosition));
        program.touch();
        return view(me, programs.save(program));
    }

    private void mergeSlots(ProgramDay day, List<SlotInput> inputs) {
        Map<UUID, ProgramSlot> existing = new HashMap<>();
        day.getSlots().forEach(s -> existing.put(s.getId(), s));
        List<ProgramSlot> kept = new ArrayList<>();
        Map<ProgramSlot, Integer> positions = new HashMap<>();
        List<Integer> newIndexes = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            SlotInput s = inputs.get(i);
            ProgramSlot slot = s.id() == null ? null : existing.get(s.id());
            if (slot == null) {
                newIndexes.add(i);
                continue;
            }
            slot.update(s.exerciseId(), s.sets(), s.repMin(), s.repMax(), s.restSeconds(), s.weightStepKg(),
                    blankToNull(s.notes()));
            kept.add(slot);
            positions.put(slot, i);
        }
        day.getSlots().removeIf(s -> !kept.contains(s));
        for (int i : newIndexes) {
            SlotInput s = inputs.get(i);
            positions.put(day.addSlot(s.exerciseId(), s.sets(), s.repMin(), s.repMax(), s.restSeconds(),
                    s.weightStepKg(), blankToNull(s.notes())), i);
        }
        positions.forEach(ProgramSlot::setPosition);
        day.getSlots().sort(Comparator.comparingInt(ProgramSlot::getPosition));
    }

    /** Parses pasted text and matches each line to the library, for the person to check before saving. */
    @Transactional(readOnly = true)
    public ImportPreview preview(UUID memberId, String text) {
        Member me = members.get(memberId);
        List<Exercise> all = library.all(me.getHousehold().getId());
        ProgramTextParser.ParsedProgram parsed = ProgramTextParser.parse(text);
        List<ImportDay> days = new ArrayList<>();
        for (int i = 0; i < parsed.days().size(); i++) {
            ProgramTextParser.ParsedDay d = parsed.days().get(i);
            List<ImportLine> lines = d.exercises().stream().map(e -> {
                ExerciseNames.Match match = ExerciseNames.match(e.name(), all);
                return new ImportLine(e.line(), e.name(), match.exercise(), match.confidence(), e.sets(),
                        e.repMin(), e.repMax(), e.restSeconds());
            }).toList();
            // Suggest the cardio finisher on every other day (2–3 a week); the person can change it.
            days.add(new ImportDay(d.name(), i % 2 == 0 && i < 5, lines));
        }
        String name = parsed.name() != null ? parsed.name() : "My program";
        return new ImportPreview(name, days, parsed.skippedLines());
    }

    public Program owned(UUID memberId, UUID programId) {
        return programs.findById(programId)
                .filter(p -> p.getMemberId().equals(memberId))
                .orElseThrow(() -> new NotFoundException("Program not found"));
    }

    public ProgramView view(Member me, Program p) {
        UUID household = me.getHousehold().getId();
        Map<String, Exercise> cache = new HashMap<>();
        java.util.function.Function<String, Exercise> lookup =
                id -> cache.computeIfAbsent(id, k -> library.find(household, k).orElse(null));
        List<DayView> days = p.getDays().stream()
                .map(d -> new DayView(d.getId(), d.getPosition(), d.getName(), d.isCardioFinisher(),
                        d.getSlots().stream()
                                .map(s -> new SlotView(s.getId(), lookup.apply(s.getExerciseId()), s.getSets(),
                                        s.getRepMin(), s.getRepMax(), s.getRestSeconds(), s.getWeightStepKg(),
                                        s.getNotes()))
                                .toList()))
                .toList();
        Map<String, Double> volume = ProgramAnalyzer.groupVolumes(p, lookup);
        long pending = p.getId() == null ? 0 : proposals.countByProgramIdAndStatus(p.getId(), ProposalStatus.PENDING);
        return new ProgramView(p.getId(), p.getName(), p.getSource(), p.getTemplateKey(), days, volume, pending);
    }

    private void validate(Member me, ProgramInput input) {
        for (DayInput d : input.days()) {
            for (SlotInput s : d.slots()) {
                if (s.repMin() > s.repMax()) {
                    throw new BadRequestException("Rep range must go from low to high");
                }
                library.requireKnown(me.getHousehold().getId(), s.exerciseId());
            }
        }
    }

    private void deactivateCurrent(UUID memberId) {
        programs.findByMemberIdAndActiveTrue(memberId).ifPresent(p -> {
            p.setActive(false);
            programs.saveAndFlush(p);
        });
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
