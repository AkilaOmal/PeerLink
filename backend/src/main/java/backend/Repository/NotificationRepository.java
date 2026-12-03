
package backend.Repository;

import backend.Model.Notification;
import backend.Model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientOrderByCreatedAtDesc(UserModel recipient);

    List<Notification> findByRecipientAndIsReadFalseOrderByCreatedAtDesc(UserModel recipient);
}
