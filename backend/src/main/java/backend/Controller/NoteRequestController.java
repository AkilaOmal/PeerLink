package backend.Controller;

import backend.Model.NoteRequest;
import backend.Model.UserModel;
import backend.Service.NoteRequestService;
import backend.Repository.UserRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
@RestController
@RequestMapping("/api/note-requests")
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
public class NoteRequestController {

    private final NoteRequestService noteRequestService;
    private final UserRepository userRepository;

    public NoteRequestController(
            NoteRequestService noteRequestService,
            UserRepository userRepository) {

        this.noteRequestService = noteRequestService;
        this.userRepository = userRepository;
    }
    // Create a new note request
    @PostMapping
    public ResponseEntity<?> createRequest(
            @RequestBody NoteRequest request,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (request.getTitle() == null
                || request.getTitle().trim().isEmpty()
                || request.getSubject() == null
                || request.getSubject().trim().isEmpty()
                || request.getTopic() == null
                || request.getTopic().trim().isEmpty()
                || request.getAcademicYear() == null
                || request.getSemester() == null) {

            return ResponseEntity.badRequest().body(
                    "Title, subject, topic, academic year and semester are required."
            );
        }

        if (request.getTitle().trim().length() > 255
                || (request.getDescription() != null
                && request.getDescription().length() > 1000)) {

            return ResponseEntity.badRequest().body(
                    "Title must not exceed 255 characters and description must not exceed 1000 characters."
            );
        }

        request.setTitle(request.getTitle().trim());
        request.setSubject(request.getSubject().trim());
        request.setTopic(request.getTopic().trim());

        NoteRequest savedRequest =
                noteRequestService.createRequest(request, user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new NoteRequestResponse(
                        savedRequest,
                        noteRequestService.getReactionCount(savedRequest),
                        false
                ));
    }
    // Get all open requests from other users
    // Get all open requests from other users
    @GetMapping
    public ResponseEntity<?> getOpenRequests(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<NoteRequestResponse> requests =
                noteRequestService.getOpenRequests(userId)
                        .stream()
                        .map(request -> new NoteRequestResponse(
                                request,
                                noteRequestService.getReactionCount(request),
                                noteRequestService.hasUserReacted(request, user)
                        ))
                        .toList();

        return ResponseEntity.ok(requests);
    }
    // Get all requests created by the logged-in user
    // Get all requests created by the logged-in user
    @GetMapping("/mine")
    public ResponseEntity<?> getMyRequests(HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<NoteRequestResponse> requests =
                noteRequestService.getMyRequests(user)
                        .stream()
                        .map(request -> new NoteRequestResponse(
                                request,
                                noteRequestService.getReactionCount(request),
                                noteRequestService.hasUserReacted(request, user)
                        ))
                        .toList();

        return ResponseEntity.ok(requests);
    }
    // React to a note request
    @PostMapping("/{requestId}/reaction")
    public ResponseEntity<?> addReaction(
            @PathVariable Long requestId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        NoteRequest request =
                noteRequestService.getRequestById(requestId);

        if (request == null) {
            return ResponseEntity.notFound().build();
        }

        boolean added =
                noteRequestService.addReaction(request, user);

        if (!added) {
            return ResponseEntity.badRequest().body(
                    "You cannot react to this request. It may already be fulfilled, closed, or you may have already reacted."
            );
        }

        return ResponseEntity.ok("Reaction added successfully.");
    }
    // Remove a reaction from a note request
    @DeleteMapping("/{requestId}/reaction")
    public ResponseEntity<?> removeReaction(
            @PathVariable Long requestId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        NoteRequest request =
                noteRequestService.getRequestById(requestId);

        if (request == null) {
            return ResponseEntity.notFound().build();
        }

        boolean removed =
                noteRequestService.removeReaction(request, user);

        if (!removed) {
            return ResponseEntity.badRequest().body(
                    "You have not reacted to this request."
            );
        }

        return ResponseEntity.ok("Reaction removed successfully.");

    }
    // Close a note request
    @PutMapping("/{requestId}/close")
    public ResponseEntity<?> closeRequest(
            @PathVariable Long requestId,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserModel user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        NoteRequest request =
                noteRequestService.getRequestById(requestId);

        if (request == null) {
            return ResponseEntity.notFound().build();
        }

        boolean closed =
                noteRequestService.closeRequest(request, user);

        if (!closed) {
            return ResponseEntity.badRequest().body(
                    "You cannot close this request. It may not belong to you or may already be closed or fulfilled."
            );
        }

        return ResponseEntity.ok("Request closed successfully.");
    }

}