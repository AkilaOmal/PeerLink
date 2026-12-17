
package backend.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "request_reactions",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"request_id", "user_id"}
                )
        }
)
public class RequestReaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private NoteRequest noteRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserModel user;

    private LocalDateTime createdAt;

    public RequestReaction() {
    }

    public RequestReaction(NoteRequest noteRequest, UserModel user) {
        this.noteRequest = noteRequest;
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public NoteRequest getNoteRequest() {
        return noteRequest;
    }

    public void setNoteRequest(NoteRequest noteRequest) {
        this.noteRequest = noteRequest;
    }

    public UserModel getUser() {
        return user;
    }

    public void setUser(UserModel user) {
        this.user = user;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
