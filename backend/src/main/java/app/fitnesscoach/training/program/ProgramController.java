package app.fitnesscoach.training.program;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.training.program.ProgramViews.ImportPreview;
import app.fitnesscoach.training.program.ProgramViews.ImportRequest;
import app.fitnesscoach.training.program.ProgramViews.ProgramInput;
import app.fitnesscoach.training.program.ProgramViews.ProgramView;
import app.fitnesscoach.training.program.ProgramViews.RecommendationView;
import app.fitnesscoach.training.program.ProgramViews.TemplateView;
import app.fitnesscoach.training.proposal.ProposalService;
import app.fitnesscoach.training.proposal.ProposalService.ProposalView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProgramController {

    private final ProgramService programs;
    private final ProposalService proposals;

    public ProgramController(ProgramService programs, ProposalService proposals) {
        this.programs = programs;
        this.proposals = proposals;
    }

    @GetMapping("/program-templates")
    public List<TemplateView> templates() {
        return programs.templates();
    }

    @GetMapping("/program-templates/recommended")
    public RecommendationView recommended(CurrentMember me) {
        return programs.recommendation(me.id());
    }

    /** Your active program, or 204 if you have none yet. */
    @GetMapping("/programs/active")
    public ResponseEntity<ProgramView> active(CurrentMember me) {
        return programs.active(me.id()).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** Start from a template. It becomes your active program and stays fully editable. */
    @PostMapping("/programs/from-template/{key}")
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramView fromTemplate(CurrentMember me, @PathVariable String key) {
        return programs.adoptTemplate(me.id(), key);
    }

    /** Parse pasted text into days and exercises, matched to the library, to check before saving. */
    @PostMapping("/programs/import/preview")
    public ImportPreview preview(CurrentMember me, @Valid @RequestBody ImportRequest body) {
        return programs.preview(me.id(), body.text());
    }

    /** Save an imported program as your active one, and check it for improvements to propose. */
    @PostMapping("/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramView create(CurrentMember me, @Valid @RequestBody ProgramInput body) {
        ProgramView created = programs.createImported(me.id(), body);
        proposals.refresh(me.id(), created.id());
        return programs.active(me.id()).orElse(created);
    }

    @PutMapping("/programs/{id}")
    public ProgramView update(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody ProgramInput body) {
        return programs.update(me.id(), id, body);
    }

    @GetMapping("/programs/{id}/proposals")
    public List<ProposalView> proposals(CurrentMember me, @PathVariable UUID id) {
        return proposals.pending(me.id(), id);
    }

    /** Re-check the program (after edits or a few weeks of logs) and list what is proposed. */
    @PostMapping("/programs/{id}/proposals/refresh")
    public List<ProposalView> refresh(CurrentMember me, @PathVariable UUID id) {
        return proposals.refresh(me.id(), id);
    }

    @PostMapping("/proposals/{id}/accept")
    public ProposalView accept(CurrentMember me, @PathVariable UUID id) {
        return proposals.accept(me.id(), id);
    }

    @PostMapping("/proposals/{id}/reject")
    public ProposalView reject(CurrentMember me, @PathVariable UUID id) {
        return proposals.reject(me.id(), id);
    }
}
