
package backend.Repository;

import backend.Model.Bookmark;
import backend.Model.UserModel;
import backend.Model.Note;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    // Get all bookmarks belonging to a user
    List<Bookmark> findByUser(UserModel user);

    // Check whether a user has already bookmarked a note
    boolean existsByUserAndNote(UserModel user, Note note);

    // Find a specific bookmark
    Optional<Bookmark> findByUserAndNote(UserModel user, Note note);

    // Find a bookmark using its ID and owner
    Optional<Bookmark> findByIdAndUser(Long id, UserModel user);
    void deleteByNote(Note note);
}

