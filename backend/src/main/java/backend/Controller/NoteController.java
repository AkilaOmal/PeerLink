
package backend.Controller;

import backend.Model.Note;
import backend.Service.NoteService;
import backend.Service.FileStorageService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import backend.Model.UserModel;
import backend.Repository.UserRepository;
import backend.Model.NoteResponse;
import backend.Model.NoteUpdateRequest;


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

    public NoteController(
            NoteService noteService,
            FileStorageService fileStorageService,
            UserRepository userRepository) {

        this.noteService = noteService;
        this.fileStorageService = fileStorageService;
        this.userRepository = userRepository;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Note> createNote(
            @ModelAttribute Note note,
            @RequestParam("file") MultipartFile file,
            HttpSession session) {

        // 1. Get the logged-in user's ID
        Long userId = (Long) session.getAttribute("userId");

        // 2. Check whether the user is logged in
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 3. Find the user in the database
        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            // 4. Store the uploaded file
            String filePath = fileStorageService.storeFile(file);

            note.setFileName(file.getOriginalFilename());
            note.setFilePath(filePath);

            // 5. Connect this note to its uploader
            note.setUploader(user);

            // 6. Save the note
            Note savedNote = noteService.saveNote(note);

            return ResponseEntity.ok(savedNote);

        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<NoteResponse>> getAllNotes(HttpSession session) {

        // Get the logged-in user's ID
        Long userId = (Long) session.getAttribute("userId");

        // Store the notes according to the user's access
        List<Note> notes;

        if (userId == null) {
            // Visitors can see public notes only
            notes = noteService.getPublicNotes();
        } else {
            // Logged-in users can see public notes and their own private notes
            notes = noteService.getVisibleNotesForUser(userId);
        }

        // Convert Note entities into safe response DTOs
        List<NoteResponse> response = notes.stream()
                .map(NoteResponse::new)
                .toList();

        return ResponseEntity.ok(response);
    }


    @GetMapping("/{id}")
    public ResponseEntity<NoteResponse> getNoteById(
            @PathVariable Long id,
            HttpSession session) {

        // 1. Find the requested note
        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        // 2. Allow everyone to view public notes
        if ("PUBLIC".equalsIgnoreCase(note.getVisibility())) {
            return ResponseEntity.ok(new NoteResponse(note));
        }

        // 3. Get the logged-in user's ID
        Long userId = (Long) session.getAttribute("userId");

        // 4. Private notes require login
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 5. Check ownership
        if (note.getUploader() == null ||
                !note.getUploader().getId().equals(userId)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 6. Return the note details to its owner
        return ResponseEntity.ok(new NoteResponse(note));
    }





// Update an existing note
    @PutMapping("/{id}")
    public ResponseEntity<NoteResponse> updateNote(
            @PathVariable Long id,
            @RequestBody NoteUpdateRequest request,
            HttpSession session) {

        // 1. Get the logged-in user's information
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        // 2. Check whether the user is logged in
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 3. Find the requested note
        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        // 4. Check ownership or admin permission
        boolean isOwner = note.getUploader() != null
                && note.getUploader().getId().equals(userId);

        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);

        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 5. Validate visibility
        if (request.getVisibility() == null ||
                (!"PUBLIC".equalsIgnoreCase(request.getVisibility())
                        && !"PRIVATE".equalsIgnoreCase(request.getVisibility()))) {

            return ResponseEntity.badRequest().build();
        }

        // 6. Update the note
        Note updatedNote = noteService.updateNote(id, request);

        return ResponseEntity.ok(new NoteResponse(updatedNote));
    }
    @DeleteMapping("/{id}")

    public ResponseEntity<Void> deleteNote(
            @PathVariable Long id,
            HttpSession session) {

        // 1. Get the logged-in user's information
        Long userId = (Long) session.getAttribute("userId");
        String userRole = (String) session.getAttribute("userRole");

        // 2. Check whether the user is logged in
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 3. Find the requested note
        Note note = noteService.getNoteById(id);

        if (note == null) {
            return ResponseEntity.notFound().build();
        }

        // 4. Check whether the user owns the note or is an admin
        boolean isOwner = note.getUploader() != null
                && note.getUploader().getId().equals(userId);

        boolean isAdmin = "ADMIN".equalsIgnoreCase(userRole);

        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 5. Delete the note and its uploaded file
        try {
            noteService.deleteNote(id);
            return ResponseEntity.noContent().build();

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadNote(
            @PathVariable Long id,
            HttpSession session) {

        // 1. Find the requested note
        Note note = noteService.getNoteById(id);

        if (note == null || note.getFilePath() == null) {
            return ResponseEntity.notFound().build();
        }

        // 2. Allow everyone to download public notes
        if (!"PUBLIC".equalsIgnoreCase(note.getVisibility())) {

            // 3. Get the logged-in user's ID
            Long userId = (Long) session.getAttribute("userId");

            // 4. Private notes require login
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            // 5. Check whether the logged-in user owns this note
            if (note.getUploader() == null ||
                    !note.getUploader().getId().equals(userId)) {

                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        try {
            // 6. Read the uploaded file
            byte[] fileData = fileStorageService.loadFile(note.getFilePath());

            // 7. Prepare the download response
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
