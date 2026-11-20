
package backend.Repository;

import backend.Model.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {

    // Get all public notes
    @Query("SELECT n FROM Note n WHERE UPPER(n.visibility) = 'PUBLIC'")
    List<Note> findPublicNotes();

    // Get public notes and the current user's private notes
    @Query("""
        SELECT n FROM Note n
        WHERE UPPER(n.visibility) = 'PUBLIC'
        OR (
            n.uploader.id = :userId
            AND UPPER(n.visibility) = 'PRIVATE'
        )
        """)
    List<Note> findVisibleNotesForUser(@Param("userId") Long userId);
    List<Note> findByUploaderId(Long userId);
}

