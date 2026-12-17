
package backend.Controller;

import backend.Model.Notification;
import backend.Model.UserModel;
import backend.Repository.UserRepository;
import backend.Service.NotificationService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(
            NotificationService notificationService,
            UserRepository userRepository) {

        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }
    @GetMapping
    public ResponseEntity<?> getNotifications(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<NotificationResponse> notifications =
                notificationService.getUserNotifications(user)
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        return ResponseEntity.ok(notifications);
    }
    public static class NotificationResponse {

        private Long id;
        private String type;
        private String message;
        private String actorName;
        private Long noteId;
        private Long noteRequestId;
        private boolean read;
        private java.time.LocalDateTime createdAt;

        public NotificationResponse(Notification notification) {
            this.id = notification.getId();
            this.type = notification.getType();
            this.message = notification.getMessage();

            if (notification.getActor() != null) {
                this.actorName =
                        notification.getActor().getFirstName()
                                + " "
                                + notification.getActor().getLastName();
            }

            if (notification.getNote() != null) {
                this.noteId = notification.getNote().getId();
            }
            if (notification.getNoteRequest() != null) {
                this.noteRequestId = notification.getNoteRequest().getId();
            }
            this.read = notification.isRead();
            this.createdAt = notification.getCreatedAt();
        }

        public Long getId() {
            return id;
        }

        public String getType() {
            return type;
        }

        public String getMessage() {
            return message;
        }

        public String getActorName() {
            return actorName;
        }

        public Long getNoteId() {
            return noteId;
        }

        public boolean isRead() {
            return read;
        }

        public java.time.LocalDateTime getCreatedAt() {
            return createdAt;
        }
        public Long getNoteRequestId() {
            return noteRequestId;
        }
    }
    @GetMapping("/unread")
    public ResponseEntity<?> getUnreadNotifications(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<NotificationResponse> notifications =
                notificationService.getUnreadNotifications(user)
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        return ResponseEntity.ok(notifications);
    }
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<?> markNotificationAsRead(
            @PathVariable Long notificationId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean updated = notificationService.markAsRead(
                notificationId, user
        );

        if (!updated) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Notification not found.");
        }

        return ResponseEntity.ok("Notification marked as read.");
    }
    @PutMapping("/read-all")
    public ResponseEntity<?> markAllNotificationsAsRead(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        notificationService.markAllAsRead(user);

        return ResponseEntity.ok("All notifications marked as read.");
    }
}
