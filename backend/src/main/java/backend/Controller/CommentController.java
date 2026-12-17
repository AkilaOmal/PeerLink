
package backend.Controller;

import backend.Model.Comment;
import backend.Model.Note;
import backend.Model.UserModel;
import backend.Repository.UserRepository;
import backend.Service.CommentService;
import backend.Service.NoteService;
import backend.Service.SpamPreventionService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/notes/{noteId}/comments")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class CommentController {

    private final CommentService commentService;
    private final NoteService noteService;
    private final UserRepository userRepository;
    private final SpamPreventionService spamPreventionService;

    public CommentController(
            CommentService commentService,
            NoteService noteService,
            UserRepository userRepository,
            SpamPreventionService spamPreventionService) {

        this.commentService = commentService;
        this.noteService = noteService;
        this.userRepository = userRepository;
        this.spamPreventionService = spamPreventionService;
    }

    // Check whether a user can access the note
    private boolean canAccessNote(Note note, Long userId) {

        if ("PUBLIC".equalsIgnoreCase(note.getVisibility())) {
            return true;
        }

        return userId != null
                && "PRIVATE".equalsIgnoreCase(note.getVisibility())
                && note.getUploader() != null
                && note.getUploader().getId().equals(userId);
    }

    // Get all comments for a note
    @GetMapping
    public ResponseEntity<?> getComments(
            @PathVariable Long noteId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        List<CommentResponse> comments =
                commentService.getCommentsByNote(note)
                        .stream()
                        .map(CommentResponse::new)
                        .toList();

        return ResponseEntity.ok(comments);
    }

    // Add a comment
    @PostMapping
    public ResponseEntity<?> addComment(
            @PathVariable Long noteId,
            @RequestBody CommentRequest request,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        if (request.getContent() == null
                || request.getContent().trim().isEmpty()
                || request.getContent().trim().length() > 1000) {

            return ResponseEntity.badRequest().body(
                    "Comment must contain between 1 and 1000 characters."
            );
        }

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        UserModel user =
                userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        // Normalize the comment content.
        String commentContent = request.getContent()
                .trim()
                .replaceAll("\\s+", " ");

        // Generate a fingerprint using the note ID and comment.
        String commentFingerprint =
                spamPreventionService.createTextFingerprint(
                        String.valueOf(note.getId()),
                        commentContent
                );

        // Maximum 5 comments per minute.
        spamPreventionService.checkRateLimit(
                user.getId(),
                "COMMENT",
                5,
                60,
                "You have submitted too many comments. Please wait before commenting again."
        );

        // Prevent identical comments on the same note within 2 minutes.
        spamPreventionService.checkDuplicate(
                user.getId(),
                "COMMENT",
                commentFingerprint,
                120,
                "You have already submitted this comment. Please wait before posting it again."
        );

        // Create the comment using the existing service.
        Comment comment = commentService.addComment(
                commentContent,
                note,
                user
        );

        // Record the action only after successful comment creation.
        spamPreventionService.recordSuccessfulAction(
                user.getId(),
                "COMMENT",
                commentFingerprint
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CommentResponse(comment));
    }

    // Add a reply to an existing comment
    @PostMapping("/{commentId}/replies")
    public ResponseEntity<?> addReply(
            @PathVariable Long noteId,
            @PathVariable Long commentId,
            @RequestBody CommentRequest request,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        if (request.getContent() == null
                || request.getContent().trim().isEmpty()
                || request.getContent().trim().length() > 1000) {

            return ResponseEntity.badRequest().body(
                    "Reply must contain between 1 and 1000 characters."
            );
        }

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        Comment parentComment =
                commentService.getCommentById(commentId);

        if (parentComment == null
                || !parentComment.getNote().getId().equals(noteId)) {

            return ResponseEntity.notFound().build();
        }

        UserModel user =
                userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        // Normalize the reply content.
        String replyContent = request.getContent()
                .trim()
                .replaceAll("\\s+", " ");

        // Generate a fingerprint using the parent comment ID and reply.
        String replyFingerprint =
                spamPreventionService.createTextFingerprint(
                        String.valueOf(parentComment.getId()),
                        replyContent
                );

        // Maximum 5 replies per minute.
        spamPreventionService.checkRateLimit(
                user.getId(),
                "REPLY",
                5,
                60,
                "You have submitted too many replies. Please wait before replying again."
        );

        // Prevent identical replies to the same parent comment within 2 minutes.
        spamPreventionService.checkDuplicate(
                user.getId(),
                "REPLY",
                replyFingerprint,
                120,
                "You have already submitted this reply. Please wait before posting it again."
        );

        // Create the reply using the existing service.
        Comment reply = commentService.addReply(
                replyContent,
                note,
                user,
                parentComment
        );

        // Record the action only after successful reply creation.
        spamPreventionService.recordSuccessfulAction(
                user.getId(),
                "REPLY",
                replyFingerprint
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CommentResponse(reply));
    }

    // Get replies for a comment
    @GetMapping("/{commentId}/replies")
    public ResponseEntity<?> getReplies(
            @PathVariable Long noteId,
            @PathVariable Long commentId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        Comment parentComment =
                commentService.getCommentById(commentId);

        if (parentComment == null
                || !parentComment.getNote().getId().equals(noteId)) {

            return ResponseEntity.notFound().build();
        }

        List<CommentResponse> replies =
                commentService.getRepliesByComment(parentComment)
                        .stream()
                        .map(CommentResponse::new)
                        .toList();

        return ResponseEntity.ok(replies);
    }

    // Delete a comment
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long noteId,
            @PathVariable Long commentId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        String userRole =
                (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        Comment comment =
                commentService.getCommentById(commentId);

        if (comment == null
                || !comment.getNote().getId().equals(noteId)) {

            return ResponseEntity.notFound().build();
        }

        boolean isOwner =
                comment.getUser().getId().equals(userId);

        boolean isAdmin =
                "ADMIN".equalsIgnoreCase(userRole);

        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(
                    HttpStatus.FORBIDDEN
            ).build();
        }

        commentService.deleteComment(comment);

        return ResponseEntity.noContent().build();
    }

    // Comment request
    public static class CommentRequest {

        private String content;

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }

    // Comment response
    public static class CommentResponse {

        private Long id;
        private String content;
        private String commenterName;
        private Long commenterId;
        private LocalDateTime createdAt;

        public CommentResponse(Comment comment) {

            this.id = comment.getId();
            this.content = comment.getContent();

            this.commenterId =
                    comment.getUser().getId();

            this.commenterName =
                    comment.getUser().getFirstName()
                            + " "
                            + comment.getUser().getLastName();

            this.createdAt = comment.getCreatedAt();
        }

        public Long getId() {
            return id;
        }

        public String getContent() {
            return content;
        }

        public String getCommenterName() {
            return commenterName;
        }

        public Long getCommenterId() {
            return commenterId;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }
}
