
package backend.Repository;

import backend.Model.Rating;
import backend.Model.Note;
import backend.Model.UserModel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    // Retrieve all ratings belonging to a particular note
    List<Rating> findByNote(Note note);

    // Find a particular user's rating for a particular note
    Optional<Rating> findByUserAndNote(UserModel user, Note note);

    // Delete all ratings belonging to a particular note
    void deleteByNote(Note note);
}
