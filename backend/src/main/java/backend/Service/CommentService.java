
package backend.Service;

import backend.Model.Comment;
import backend.Model.Note;
import backend.Model.UserModel;
import backend.Repository.CommentRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import backend.Service.NotificationService;
@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final NotificationService notificationService;

    public CommentService(
            CommentRepository commentRepository,
            NotificationService notificationService) {

        this.commentRepository = commentRepository;
        this.notificationService = notificationService;
    }

    // Get all comments for a particular note
    public List<Comment> getCommentsByNote(Note note) {
        return commentRepository.findByNoteAndParentCommentIsNullOrderByCreatedAtDesc(note);
    }
    // Get all replies for a particular comment
    public List<Comment> getRepliesByComment(Comment parentComment) {
        return commentRepository.findByParentCommentOrderByCreatedAtAsc(parentComment);
    }
    // Add a new comment
    public Comment addComment(String content, Note note, UserModel user) {

        Comment comment = new Comment(content, note, user);

        Comment savedComment = commentRepository.save(comment);

        UserModel noteOwner = note.getUploader();

        // Don't notify the user when they comment on their own note.
        if (noteOwner != null &&
                !noteOwner.getId().equals(user.getId())) {

            notificationService.createNotification(
                    noteOwner,
                    user,
                    "COMMENT",
                    user.getFirstName() + " commented on your note: " + note.getTitle(),
                    note
            );
        }

        return savedComment;
    }

    // Add a reply to an existing comment
    public Comment addReply(String content, Note note, UserModel user, Comment parentComment) {

        Comment reply = new Comment(content, note, user, parentComment);

        Comment savedReply = commentRepository.save(reply);

        UserModel originalCommenter = parentComment.getUser();

        // Don't notify users when they reply to their own comment.
        if (originalCommenter != null &&
                !originalCommenter.getId().equals(user.getId())) {

            notificationService.createNotification(
                    originalCommenter,
                    user,
                    "REPLY",
                    user.getFirstName() + " replied to your comment.",
                    note
            );
        }

        return savedReply;
    }
    // Find a comment by its ID
    public Comment getCommentById(Long id) {
        return commentRepository.findById(id).orElse(null);
    }

    // Delete a comment
    public void deleteComment(Comment comment) {
        commentRepository.delete(comment);
    }
}
