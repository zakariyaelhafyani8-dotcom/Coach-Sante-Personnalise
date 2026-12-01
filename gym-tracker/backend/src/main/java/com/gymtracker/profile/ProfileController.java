package com.gymtracker.profile;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Users, Profiles & Goals", description = "Gestion du compte utilisateur, profil santé et objectifs")
public class ProfileController {

    private final ProfileService profileService;
    private final UserService userService;

    public ProfileController(ProfileService profileService, UserService userService) {
        this.profileService = profileService;
        this.userService = userService;
    }

    @GetMapping("/api/users/me")
    @Operation(summary = "Récupérer les informations du compte connecté")
    public ResponseEntity<UserSummaryDto> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.getUserSummary(user));
    }

    @GetMapping("/api/profiles/me")
    @Operation(summary = "Récupérer le profil physique et santé complet")
    public ResponseEntity<HealthProfileDto> getMyProfile(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.getMyProfile(user));
    }

    @PutMapping("/api/profiles/me")
    @Operation(summary = "Mettre à jour le profil physique et santé complet")
    public ResponseEntity<HealthProfileDto> updateMyProfile(@AuthenticationPrincipal UserDetails userDetails,
                                                            @RequestBody HealthProfileDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.updateMyProfile(user, dto));
    }

    @GetMapping("/api/goals")
    @Operation(summary = "Lister les objectifs sportifs et nutritionnels")
    public ResponseEntity<List<UserGoalDto>> getGoals(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.getGoals(user));
    }

    @PostMapping("/api/goals")
    @Operation(summary = "Créer un objectif sportif ou nutritionnel")
    public ResponseEntity<UserGoalDto> createGoal(@AuthenticationPrincipal UserDetails userDetails,
                                                  @Valid @RequestBody UserGoalDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.createGoal(user, dto));
    }

    @PutMapping("/api/goals/{id}")
    @Operation(summary = "Mettre à jour un objectif")
    public ResponseEntity<UserGoalDto> updateGoal(@AuthenticationPrincipal UserDetails userDetails,
                                                  @PathVariable Long id,
                                                  @Valid @RequestBody UserGoalDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(profileService.updateGoal(user, id, dto));
    }

    @DeleteMapping("/api/goals/{id}")
    @Operation(summary = "Supprimer un objectif")
    public ResponseEntity<Void> deleteGoal(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        profileService.deleteGoal(user, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lister tous les utilisateurs (ADMIN uniquement)")
    public ResponseEntity<List<UserSummaryDto>> listAllUsers() {
        return ResponseEntity.ok(profileService.getAllUsers());
    }
}
