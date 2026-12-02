package com.gymtracker.program;

import com.gymtracker.ai.AiDtos;
import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/programs")
public class ProgramController {

    private final ProgramService programService;
    private final ProgramEditingService programEditingService;
    private final UserService userService;

    public ProgramController(ProgramService programService,
                             ProgramEditingService programEditingService,
                             UserService userService) {
        this.programService = programService;
        this.programEditingService = programEditingService;
        this.userService = userService;
    }

    @PostMapping("/generate")
    public ResponseEntity<ProgramDtos.ProgramDto> generate(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AiDtos.ProgramRequestDto request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.generateProgram(user, request, idempotencyKey));
    }

    @PostMapping("/{id}/edits/preview")
    public ResponseEntity<ProgramEditDtos.ProgramEditPreviewDto> previewEdit(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestBody ProgramEditDtos.ProgramEditRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programEditingService.previewEdit(user, id, request));
    }

    @PostMapping("/{id}/edits")
    public ResponseEntity<ProgramDtos.ProgramDto> saveEdit(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestBody ProgramEditDtos.ProgramEditRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programEditingService.saveEdit(user, id, request));
    }

    @GetMapping
    public ResponseEntity<List<ProgramDtos.ProgramSummaryDto>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.listPrograms(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramDtos.ProgramDto> get(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.getProgram(user, id));
    }

    @GetMapping("/{id}/versions/{versionNumber}")
    public ResponseEntity<ProgramDtos.ProgramVersionDto> getVersion(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @PathVariable Integer versionNumber) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.getVersion(user, id, versionNumber));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProgramDtos.ProgramDto> updateStatus(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestParam String status) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.updateStatus(user, id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        programService.deleteProgram(user, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<ProgramDtos.ProgramFeedbackDto> submitFeedback(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody ProgramDtos.ProgramFeedbackRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.submitFeedback(user, id, request));
    }

    @GetMapping("/{id}/feedback")
    public ResponseEntity<List<ProgramDtos.ProgramFeedbackDto>> feedback(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.getFeedback(user, id));
    }

    @GetMapping("/{id}/evaluation")
    public ResponseEntity<ProgramDtos.ProgramEvaluationDto> evaluation(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.evaluateProgram(user, id));
    }

    @PostMapping("/{id}/reassess")
    public ResponseEntity<ProgramDtos.ProgramDto> reassess(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.reassessProgram(user, id));
    }

    @GetMapping("/{id}/adaptations")
    public ResponseEntity<List<ProgramDtos.ProgramAdaptationDto>> adaptations(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(programService.getAdaptationHistory(user, id));
    }
}
