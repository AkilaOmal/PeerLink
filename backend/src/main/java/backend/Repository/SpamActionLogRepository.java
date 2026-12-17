
package backend.Repository;

import backend.Model.SpamActionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface SpamActionLogRepository
        extends JpaRepository<SpamActionLog, Long> {

    // Count how many times a user performed an action after a given time.
    long countByUserIdAndActionTypeAndCreatedAtAfter(
            Long userId,
            String actionType,
            LocalDateTime cutoff
    );

    // Check whether the user recently submitted identical content.
    boolean existsByUserIdAndActionTypeAndContentFingerprintAndCreatedAtAfter(
            Long userId,
            String actionType,
            String contentFingerprint,
            LocalDateTime cutoff
    );
    boolean existsByUserIdAndActionTypeAndContentFingerprint(
            Long userId,
            String actionType,
            String contentFingerprint
    );
}
