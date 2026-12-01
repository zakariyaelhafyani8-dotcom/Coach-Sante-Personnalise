package com.gymtracker.notification;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Alertes santé, rappels et conseils générés")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister les notifications de l'utilisateur")
    public ResponseEntity<List<NotificationService.NotificationDto>> getNotifications(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(notificationService.getUserNotifications(user));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public ResponseEntity<NotificationService.NotificationDto> markRead(@AuthenticationPrincipal UserDetails userDetails,
                                                                        @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(notificationService.markAsRead(user, id));
    }
}
