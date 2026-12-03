
package backend.Service;

import backend.Model.Notification;
import backend.Model.UserModel;
import backend.Model.Note;
import backend.Repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import backend.Model.NoteRequest;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification createNotification(
            UserModel recipient,
            UserModel actor,
            String type,
            String message,
            Note note) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setActor(actor);
        notification.setType(type);
        notification.setMessage(message);
        notification.setNote(note);
        notification.setRead(false);

        return notificationRepository.save(notification);
    }
    public Notification createRequestNotification(
            UserModel recipient,
            UserModel actor,
            String type,
            String message,
            NoteRequest noteRequest) {

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setActor(actor);
        notification.setType(type);
        notification.setMessage(message);
        notification.setNoteRequest(noteRequest);
        notification.setRead(false);

        return notificationRepository.save(notification);
    }

    public List<Notification> getUserNotifications(UserModel recipient) {
        return notificationRepository
                .findByRecipientOrderByCreatedAtDesc(recipient);
    }

    public List<Notification> getUnreadNotifications(UserModel recipient) {
        return notificationRepository
                .findByRecipientAndIsReadFalseOrderByCreatedAtDesc(recipient);
    }
    public boolean markAsRead(Long notificationId, UserModel recipient) {

        Notification notification =
                notificationRepository.findById(notificationId).orElse(null);

        if (notification == null) {
            return false;
        }

        // Ensure users can only update their own notifications.
        if (!notification.getRecipient().getId().equals(recipient.getId())) {
            return false;
        }

        notification.setRead(true);
        notificationRepository.save(notification);

        return true;
    }
    public void markAllAsRead(UserModel recipient) {

        List<Notification> notifications =
                notificationRepository
                        .findByRecipientAndIsReadFalseOrderByCreatedAtDesc(recipient);

        for (Notification notification : notifications) {
            notification.setRead(true);
        }

        notificationRepository.saveAll(notifications);
    }
}
