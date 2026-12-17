
package backend.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "spam_action_log",
        indexes = {
                @Index(
                        name = "idx_spam_user_action_created",
                        columnList = "user_id, action_type, created_at"
                ),
                @Index(
                        name = "idx_spam_user_action_fingerprint_created",
                        columnList = "user_id, action_type, content_fingerprint, created_at"
                )
        }
)
public class SpamActionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "action_type", nullable = false, length = 40)
    private String actionType;

    @Column(name = "content_fingerprint", length = 64)
    private String contentFingerprint;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public SpamActionLog() {
    }

    public SpamActionLog(
            Long userId,
            String actionType,
            String contentFingerprint
    ) {
        this.userId = userId;
        this.actionType = actionType;
        this.contentFingerprint = contentFingerprint;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getContentFingerprint() {
        return contentFingerprint;
    }

    public void setContentFingerprint(String contentFingerprint) {
        this.contentFingerprint = contentFingerprint;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
