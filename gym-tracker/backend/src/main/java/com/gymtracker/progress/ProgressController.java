package com.gymtracker.progress;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
@Tag(name = "Progress", description = "Suivi du poids et des mensurations corporelles")
public class ProgressController {

    private final ProgressService progressService;
    private final UserService userService;

    public ProgressController(ProgressService progressService, UserService userService) {
        this.progressService = progressService;
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister l'historique du poids et des mensurations")
    public ResponseEntity<List<ProgressService.ProgressRecordDto>> getProgress(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(progressService.getProgress(user));
    }

    @PostMapping
    @Operation(summary = "Enregistrer une nouvelle mesure corporelle")
    public ResponseEntity<ProgressService.ProgressRecordDto> addProgress(@AuthenticationPrincipal UserDetails userDetails,
                                                                         @Valid @RequestBody ProgressService.ProgressRecordDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(progressService.addProgress(user, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une mesure corporelle")
    public ResponseEntity<Void> deleteProgress(@AuthenticationPrincipal UserDetails userDetails,
                                               @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        progressService.deleteProgress(user, id);
        return ResponseEntity.noContent().build();
    }
}
