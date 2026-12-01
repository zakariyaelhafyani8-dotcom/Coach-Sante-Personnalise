package com.gymtracker.notification;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void create(User user, String title, String message, String category) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setCategory(category);
        notification.setIsRead(false);
        repository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getUserNotifications(User user) {
        return repository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(n -> new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.getCategory(), n.getIsRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public NotificationDto markAsRead(User user, Long id) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + id));
        if (!n.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to notification");
        }
        n.setIsRead(true);
        Notification saved = repository.save(n);
        return new NotificationDto(saved.getId(), saved.getTitle(), saved.getMessage(), saved.getCategory(), saved.getIsRead(), saved.getCreatedAt());
    }

    public record NotificationDto(Long id, String title, String message, String category, Boolean isRead, LocalDateTime createdAt) {}
}
