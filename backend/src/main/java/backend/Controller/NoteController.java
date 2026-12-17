
package backend.Controller;

import backend.Model.Note;
import backend.Model.NoteResponse;
import backend.Model.NoteUpdateRequest;
import backend.Model.UserModel;

import backend.Service.NoteService;
import backend.Service.FileStorageService;

import backend.Repository.UserRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import backend.Service.NoteRequestService;
import backend.Service.SpamPreventionService;
@RestController
@RequestMapping("/api/notes")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class NoteController {

    private final NoteService noteService;
    private final FileStorageService fileStorageService;
    private final UserRepository userRepository;
    private final NoteRequestService noteRequestService;
    private final SpamPreventionService spamPreventionService;

    public NoteController(
            NoteService noteService,
            FileStorageService fileStorageService,
            UserRepository userRepository, NoteRequestService noteRequestService,
            SpamPreventionService spamPreventionService) {

        this.noteService = noteService;
        this.fileStorageService = fileStorageService;
        this.userRepository = userRepository;
        this.noteRequestService = noteRequestService;
        this.spamPreventionService = spamPreventionService;
    }

    // ==========================================
    // 1. UPLOAD A NEW NOTE
    // ==========================================

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Note> createNote(
            @ModelAttribute Note note,
            @RequestParam("file") MultipartFile file,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
// Calculate the actual file-content fingerprint before storing it.
            String fileFingerprint =
                    spamPreventionService.createFileFingerprint(file);

// Maximum 3 successful note uploads within 10 minutes.
            spamPreventionService.checkRateLimit(
                    user.getId(),
                    "NOTE_UPLOAD",
                    3,
                    600,
                    "You have uploaded too many notes. Please try again in a few minutes."
            );

// Prevent this user from uploading identical file content again.
            spamPreventionService.checkFileDuplicate(
                    user.getId(),
                    "NOTE_UPLOAD",
                    fileFingerprint,
                    "You have already uploaded this file."
            );
            String filePath = fileStorageService.storeFile(file);

            note.setFileName(file.getOriginalFilename());
            note.setFilePath(filePath);

            note.setUploader(user);

            Note savedNote = noteService.saveNote(note);
            // Record the upload after the note has been saved successfully.
            spamPreventionService.recordSuccessfulAction(
                    user.getId(),
                    "NOTE_UPLOAD",
                    fileFingerprint
            );
            noteRequestService.fulfilMatchingRequests(savedNote, user);
            return ResponseEntity.ok(savedNote);

        } catch (IOException e) {

            return ResponseEntity.internalServerError().build();
        }
    }

    // ==========================================
    // 2. GET ALL VISIBLE NOTES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<NoteResponse>> getAllNotes(
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        List<Note> notes;

        if (userId == null) {

            notes = noteService.getPublicNotes();

        } else {

            notes = noteService.getVisibleNotesForUser(userId);
        }

        List<NoteResponse> response = notes.stream()
                .map(NoteResponse::new)
                .toList();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 3. GET NOTES UPLOADED BY CURRENT USER
    // ==========================================

    @GetMapping("/mine")
    public ResponseEntity<List<NoteResponse>> getMyUploadedNotes(
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<Note> notes =
                noteService.getNotesUploadedByUser(userId);

        List<NoteResponse> response = notes.stream()
                .map(NoteResponse::new)
                .toList();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // 4. GET A SINGLE NOTE BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<NoteResponse> getNoteById(
            @PathVariable Long id,
            HttpSession session) {

        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        if ("PUBLIC".equalsIgnoreCase(note.getVisibility())) {

            return ResponseEntity.ok(new NoteResponse(note));
        }

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (note.getUploader() == null ||
                !note.getUploader().getId().equals(userId)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(new NoteResponse(note));
    }

    // ==========================================
    // 5. UPDATE AN EXISTING NOTE
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<NoteResponse> updateNote(
            @PathVariable Long id,
            @RequestBody NoteUpdateRequest request,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        boolean isOwner = note.getUploader() != null
                && note.getUploader().getId().equals(userId);

        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);

        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        if (request.getVisibility() == null ||
                (!"PUBLIC".equalsIgnoreCase(request.getVisibility())
                        && !"PRIVATE".equalsIgnoreCase(request.getVisibility()))) {

            return ResponseEntity.badRequest().build();
        }

        Note updatedNote = noteService.updateNote(id, request);

        return ResponseEntity.ok(new NoteResponse(updatedNote));
    }

    // ==========================================
    // 6. DELETE A NOTE
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNote(
            @PathVariable Long id,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        boolean isOwner = note.getUploader() != null
                && note.getUploader().getId().equals(userId);

        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);

        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        try {

            noteService.deleteNote(id);

            return ResponseEntity.noContent().build();

        } catch (IOException e) {

            e.printStackTrace();

            return ResponseEntity.internalServerError().build();
        }
    }

    // ==========================================
    // 7. DOWNLOAD A NOTE
    // ==========================================

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadNote(
            @PathVariable Long id,
            HttpSession session) {

        Note note = noteService.getNoteById(id);

        if (note == null || note.getFilePath() == null) {
            return ResponseEntity.notFound().build();
        }

        if (!"PUBLIC".equalsIgnoreCase(note.getVisibility())) {

            Long userId = (Long) session.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            if (note.getUploader() == null ||
                    !note.getUploader().getId().equals(userId)) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        try {

            byte[] fileData =
                    fileStorageService.loadFile(note.getFilePath());

            HttpHeaders headers = new HttpHeaders();

            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

            headers.setContentDispositionFormData(
                    "attachment",
                    note.getFileName()
            );

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(fileData);

        } catch (IOException e) {

            return ResponseEntity.internalServerError().build();
        }
    }
}
