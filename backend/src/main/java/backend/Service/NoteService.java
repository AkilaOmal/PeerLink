
package backend.Service;

import backend.Model.Note;
import backend.Repository.NoteRepository;
import backend.Repository.RatingRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.io.IOException;
import backend.Model.NoteUpdateRequest;
import backend.Repository.BookmarkRepository;
import backend.Repository.CommentRepository;
import backend.Repository.RatingRepository;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final FileStorageService fileStorageService;
    private final BookmarkRepository bookmarkRepository;
    private final CommentRepository commentRepository;

    private final RatingRepository ratingRepository;

    public NoteService(
            NoteRepository noteRepository,
            FileStorageService fileStorageService,
            BookmarkRepository bookmarkRepository,
            CommentRepository commentRepository,
            RatingRepository ratingRepository) {

        this.noteRepository = noteRepository;
        this.fileStorageService = fileStorageService;
        this.bookmarkRepository = bookmarkRepository;
        this.commentRepository = commentRepository;
        this.ratingRepository = ratingRepository;
    }

    // Save a new note
    public Note saveNote(Note note) {
        return noteRepository.save(note);
    }

    // Get public notes for visitors who are not logged in
    public List<Note> getPublicNotes() {
        return noteRepository.findPublicNotes();
    }

    // Get public notes and the logged-in user's private notes
    public List<Note> getVisibleNotesForUser(Long userId) {
        return noteRepository.findVisibleNotesForUser(userId);
    }

    // Retrieve a note by ID
    public Note getNoteById(Long id) {
        return noteRepository.findById(id).orElse(null);
    }
    // Update an existing note
    public Note updateNote(Long id, NoteUpdateRequest request) {

        Note note = noteRepository.findById(id).orElse(null);

        if (note == null) {
            return null;
        }

        note.setTitle(request.getTitle());
        note.setSubject(request.getSubject());
        note.setTopic(request.getTopic());
        note.setAcademicYear(request.getAcademicYear());
        note.setSemester(request.getSemester());
        note.setNoteType(request.getNoteType());
        note.setDescription(request.getDescription());
        note.setVisibility(request.getVisibility());

        return noteRepository.save(note);
    }

    // Delete a note
    // Delete a note and its uploaded file
    // Delete a note and its uploaded file
    // Delete a note, its uploaded file, bookmarks, and comments
    // Delete a note, its file, bookmarks, comments, and ratings
    public void deleteNote(Long id) throws IOException {
        Note note = noteRepository.findById(id).orElse(null);

        if (note == null) return;

        // Delete the physical uploaded file
        fileStorageService.deleteFile(note.getFilePath());

        // Delete associated bookmarks
        bookmarkRepository.deleteByNote(note);

        // Delete associated comments
        commentRepository.deleteByNote(note);

        // Delete associated ratings
        ratingRepository.deleteByNote(note);

        // Finally, delete the note
        noteRepository.delete(note);
    }
}
