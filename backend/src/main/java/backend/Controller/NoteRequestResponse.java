package backend.Controller;

import backend.Model.NoteRequest;
import java.time.LocalDateTime;

public class NoteRequestResponse {

    private Long id;
    private String title;
    private String subject;
    private String topic;
    private Integer academicYear;
    private Integer semester;
    private String description;
    private String status;

    private Long requesterId;
    private String requesterName;

    private LocalDateTime createdAt;
    private long reactionCount;
    private boolean hasReacted;

    public NoteRequestResponse(
            NoteRequest request,
            long reactionCount,
            boolean hasReacted) {

        this.id = request.getId();
        this.title = request.getTitle();
        this.subject = request.getSubject();
        this.topic = request.getTopic();
        this.academicYear = request.getAcademicYear();
        this.semester = request.getSemester();
        this.description = request.getDescription();
        this.status = request.getStatus();

        this.requesterId = request.getRequester().getId();

        this.requesterName =
                request.getRequester().getFirstName()
                        + " "
                        + request.getRequester().getLastName();

        this.createdAt = request.getCreatedAt();

        this.reactionCount = reactionCount;
        this.hasReacted = hasReacted;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSubject() { return subject; }
    public String getTopic() { return topic; }
    public Integer getAcademicYear() { return academicYear; }
    public Integer getSemester() { return semester; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public Long getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public long getReactionCount() {
        return reactionCount;
    }

    public boolean isHasReacted() {
        return hasReacted;
    }
}