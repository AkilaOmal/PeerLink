
package backend.Service;

import backend.Model.Rating;
import backend.Model.Note;
import backend.Model.UserModel;
import backend.Repository.RatingRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;

    public RatingService(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    // Get all ratings for a particular note
    public List<Rating> getRatingsByNote(Note note) {
        return ratingRepository.findByNote(note);
    }

    // Find a user's existing rating for a note
    public Optional<Rating> getUserRating(UserModel user, Note note) {
        return ratingRepository.findByUserAndNote(user, note);
    }

    // Add or update a user's rating
    public Rating saveOrUpdateRating(
            Integer score,
            Note note,
            UserModel user) {

        Optional<Rating> existingRating =
                ratingRepository.findByUserAndNote(user, note);

        if (existingRating.isPresent()) {
            Rating rating = existingRating.get();
            rating.setScore(score);
            return ratingRepository.save(rating);
        }

        Rating rating = new Rating(score, note, user);
        return ratingRepository.save(rating);
    }

    // Delete all ratings associated with a note
    public void deleteRatingsByNote(Note note) {
        ratingRepository.deleteByNote(note);
    }
}
