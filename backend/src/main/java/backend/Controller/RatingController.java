
package backend.Controller;

import backend.Model.Note;
import backend.Model.Rating;
import backend.Model.UserModel;
import backend.Repository.UserRepository;
import backend.Service.NoteService;
import backend.Service.RatingService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notes/{noteId}/ratings")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class RatingController {

    private final RatingService ratingService;
    private final NoteService noteService;
    private final UserRepository userRepository;

    public RatingController(
            RatingService ratingService,
            NoteService noteService,
            UserRepository userRepository) {

        this.ratingService = ratingService;
        this.noteService = noteService;
        this.userRepository = userRepository;
    }

    // Check whether the logged-in user can access the note
    private boolean canAccessNote(Note note, Long userId) {

        if ("PUBLIC".equalsIgnoreCase(note.getVisibility())) {
            return true;
        }

        return userId != null
                && "PRIVATE".equalsIgnoreCase(note.getVisibility())
                && note.getUploader() != null
                && note.getUploader().getId().equals(userId);
    }

    // Get rating summary for a note
    @GetMapping
    public ResponseEntity<?> getRatings(
            @PathVariable Long noteId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if (!canAccessNote(note, userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<Rating> ratings =
                ratingService.getRatingsByNote(note);

        double averageRating = ratings.stream()
                .mapToInt(Rating::getScore)
                .average()
                .orElse(0.0);

        Integer myRating = null;

        if (userId != null) {
            UserModel user =
                    userRepository.findById(userId).orElse(null);

            if (user != null) {
                myRating = ratingService
                        .getUserRating(user, note)
                        .map(Rating::getScore)
                        .orElse(null);
            }
        }

        return ResponseEntity.ok(
                new RatingResponse(
                        averageRating,
                        ratings.size(),
                        myRating
                )
        );
    }

    // Add or update a rating
    @PostMapping
    public ResponseEntity<?> saveRating(
            @PathVariable Long noteId,
            @RequestBody RatingRequest request,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).body("Please log in to rate a note.");
        }

        if (request.getScore() == null
                || request.getScore() < 1
                || request.getScore() > 5) {

            return ResponseEntity.badRequest()
                    .body("Rating must be between 1 and 5.");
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

        Rating rating = ratingService.saveOrUpdateRating(
                request.getScore(),
                note,
                user
        );

        return ResponseEntity.ok(
                new SavedRatingResponse(rating.getScore())
        );
    }

    // Request class
    public static class RatingRequest {

        private Integer score;

        public Integer getScore() {
            return score;
        }

        public void setScore(Integer score) {
            this.score = score;
        }
    }

    // Response class for rating summary
    public static class RatingResponse {

        private double averageRating;
        private int totalRatings;
        private Integer myRating;

        public RatingResponse(
                double averageRating,
                int totalRatings,
                Integer myRating) {

            this.averageRating = averageRating;
            this.totalRatings = totalRatings;
            this.myRating = myRating;
        }

        public double getAverageRating() {
            return averageRating;
        }

        public int getTotalRatings() {
            return totalRatings;
        }

        public Integer getMyRating() {
            return myRating;
        }
    }

    // Response class after saving a rating
    public static class SavedRatingResponse {

        private Integer score;

        public SavedRatingResponse(Integer score) {
            this.score = score;
        }

        public Integer getScore() {
            return score;
        }
    }
}
