package com.gymtracker.lifestyle;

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
@RequestMapping("/api/lifestyle")
@Tag(name = "Lifestyle", description = "Historique d'analyses lifestyle, sommeil et activité quotidienne")
public class LifestyleController {

    private final LifestyleService lifestyleService;
    private final UserService userService;

    public LifestyleController(LifestyleService lifestyleService, UserService userService) {
        this.lifestyleService = lifestyleService;
        this.userService = userService;
    }

    @GetMapping("/records")
    @Operation(summary = "Lister les analyses de mode de vie enregistrées")
    public ResponseEntity<List<LifestyleService.LifestyleRecordDto>> getRecords(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(lifestyleService.getLifestyleRecords(user));
    }

    @GetMapping("/sleep")
    @Operation(summary = "Lister les enregistrements de sommeil")
    public ResponseEntity<List<LifestyleService.SleepRecordDto>> getSleep(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(lifestyleService.getSleepRecords(user));
    }

    @PostMapping("/sleep")
    @Operation(summary = "Enregistrer une nuit de sommeil")
    public ResponseEntity<LifestyleService.SleepRecordDto> addSleep(@AuthenticationPrincipal UserDetails userDetails,
                                                                    @Valid @RequestBody LifestyleService.SleepRecordDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(lifestyleService.addSleepRecord(user, dto));
    }

    @GetMapping("/activity")
    @Operation(summary = "Lister l'activité quotidienne")
    public ResponseEntity<List<LifestyleService.DailyActivityDto>> getActivity(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(lifestyleService.getDailyActivities(user));
    }

    @PostMapping("/activity")
    @Operation(summary = "Enregistrer une activité quotidienne")
    public ResponseEntity<LifestyleService.DailyActivityDto> addActivity(@AuthenticationPrincipal UserDetails userDetails,
                                                                         @Valid @RequestBody LifestyleService.DailyActivityDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(lifestyleService.addDailyActivity(user, dto));
    }
}
