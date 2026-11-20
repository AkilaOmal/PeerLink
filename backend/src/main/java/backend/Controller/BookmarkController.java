
package backend.Controller;

import backend.Model.Bookmark;
import backend.Model.Note;
import backend.Model.NoteResponse;
import backend.Model.UserModel;
import backend.Repository.UserRepository;
import backend.Service.BookmarkService;
import backend.Service.NoteService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class BookmarkController {

    private final BookmarkService bookmarkService;
    private final NoteService noteService;
    private final UserRepository userRepository;

    public BookmarkController(
            BookmarkService bookmarkService,
            NoteService noteService,
            UserRepository userRepository) {

        this.bookmarkService = bookmarkService;
        this.noteService = noteService;
        this.userRepository = userRepository;
    }

    // Get all bookmarks belonging to the logged-in user
    @GetMapping
    public ResponseEntity<List<NoteResponse>> getMyBookmarks(
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<NoteResponse> savedNotes =
                bookmarkService.getUserBookmarks(user)
                        .stream()
                        .map(Bookmark::getNote)
                        .filter(note ->
                                "PUBLIC".equalsIgnoreCase(note.getVisibility())
                                        || (
                                        "PRIVATE".equalsIgnoreCase(note.getVisibility())
                                                && note.getUploader() != null
                                                && note.getUploader().getId().equals(userId)
                                )
                        )
                        .map(NoteResponse::new)
                        .toList();

        return ResponseEntity.ok(savedNotes);
    }

    // Save a note to the logged-in user's bookmarks
    @PostMapping("/{noteId}")
    public ResponseEntity<NoteResponse> saveBookmark(
            @PathVariable Long noteId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        boolean isPublic =
                "PUBLIC".equalsIgnoreCase(note.getVisibility());

        boolean isOwner =
                note.getUploader() != null
                        && note.getUploader().getId().equals(userId);

        if (!isPublic && !isOwner) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        bookmarkService.saveBookmark(user, note);

        return ResponseEntity.ok(new NoteResponse(note));
    }

    // Remove a note from the logged-in user's bookmarks
    @DeleteMapping("/{noteId}")
    public ResponseEntity<Void> removeBookmark(
            @PathVariable Long noteId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Note note = noteService.getNoteById(noteId);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        bookmarkService.removeBookmark(user, note);

        return ResponseEntity.noContent().build();
    }
}
