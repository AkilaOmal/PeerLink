
package backend.Repository;

import backend.Model.Comment;
import backend.Model.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Retrieve all comments belonging to a particular note
    List<Comment> findByNoteOrderByCreatedAtDesc(Note note);
    void deleteByNote(Note note);
    List<Comment> findByParentCommentOrderByCreatedAtAsc(Comment parentComment);
    List<Comment> findByNoteAndParentCommentIsNullOrderByCreatedAtDesc(Note note);

}

