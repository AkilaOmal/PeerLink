
package backend.Service;

import backend.Model.Comment;
import backend.Model.Note;
import backend.Model.UserModel;
import backend.Repository.CommentRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    // Get all comments for a particular note
    public List<Comment> getCommentsByNote(Note note) {
        return commentRepository.findByNoteOrderByCreatedAtDesc(note);
    }

    // Add a new comment
    public Comment addComment(String content, Note note, UserModel user) {
        Comment comment = new Comment(content, note, user);
        return commentRepository.save(comment);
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
