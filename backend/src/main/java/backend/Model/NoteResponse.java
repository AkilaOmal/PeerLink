
package backend.Model;

public class NoteResponse {

    private Long id;
    private String title;
    private String subject;
    private String topic;
    private Integer academicYear;
    private Integer semester;
    private String noteType;
    private String description;
    private String visibility;
    private String fileName;
    private String filePath;

    private String uploaderName;
    private String uploaderEmail;
    private Long uploaderId;

    public NoteResponse(Note note) {

        this.id = note.getId();
        this.title = note.getTitle();
        this.subject = note.getSubject();
        this.topic = note.getTopic();
        this.academicYear = note.getAcademicYear();
        this.semester = note.getSemester();
        this.noteType = note.getNoteType();
        this.description = note.getDescription();
        this.visibility = note.getVisibility();
        this.fileName = note.getFileName();
        this.filePath = note.getFilePath();

        if (note.getUploader() != null) {
            this.uploaderId = note.getUploader().getId();
            this.uploaderName =
                    note.getUploader().getFirstName() + " " +
                            note.getUploader().getLastName();

            this.uploaderEmail = note.getUploader().getEmail();
        } else {
            this.uploaderName = "Unknown uploader";
            this.uploaderEmail = "";
        }
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSubject() { return subject; }
    public String getTopic() { return topic; }
    public Integer getAcademicYear() { return academicYear; }
    public Integer getSemester() { return semester; }
    public String getNoteType() { return noteType; }
    public String getDescription() { return description; }
    public String getVisibility() { return visibility; }
    public String getFileName() { return fileName; }
    public String getFilePath() { return filePath; }
    public String getUploaderName() { return uploaderName; }
    public String getUploaderEmail() { return uploaderEmail; }
    public Long getUploaderId() {
        return uploaderId;
    }
}
