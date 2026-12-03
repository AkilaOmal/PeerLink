
package backend.Service;

import backend.Model.NoteRequest;
import backend.Model.UserModel;
import backend.Repository.NoteRequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import backend.Model.RequestReaction;
import backend.Repository.RequestReactionRepository;
import backend.Model.Note;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
@Service
public class NoteRequestService {

    private final NoteRequestRepository noteRequestRepository;
    private final RequestReactionRepository reactionRepository;
    private final NotificationService notificationService;

    public NoteRequestService(
            NoteRequestRepository noteRequestRepository,
            RequestReactionRepository reactionRepository,
            NotificationService notificationService) {

        this.noteRequestRepository = noteRequestRepository;
        this.reactionRepository = reactionRepository;
        this.notificationService = notificationService;
    }

    // Create a new note request
    public NoteRequest createRequest(NoteRequest request, UserModel requester) {

        request.setRequester(requester);
        request.setStatus("OPEN");

        return noteRequestRepository.save(request);
    }

    // Retrieve all open requests
    public List<NoteRequest> getOpenRequests(Long currentUserId) {

        return noteRequestRepository
                .findByStatusAndRequester_IdNotOrderByCreatedAtDesc(
                        "OPEN",
                        currentUserId
                );
    }

    // Retrieve requests created by a particular user
    public List<NoteRequest> getMyRequests(UserModel requester) {
        return noteRequestRepository
                .findByRequesterOrderByCreatedAtDesc(requester);
    }

    // Find a request by ID
    public NoteRequest getRequestById(Long id) {
        return noteRequestRepository.findById(id).orElse(null);
    }
    // Add a reaction to a note request
    public boolean addReaction(NoteRequest request, UserModel user) {

        if (request == null || user == null) {
            return false;
        }

        if (!"OPEN".equalsIgnoreCase(request.getStatus())) {
            return false;
        }

        // Prevent the request creator from reacting to their own request
        if (request.getRequester() != null
                && request.getRequester().getId().equals(user.getId())) {
            return false;
        }

        // Prevent duplicate reactions
        if (reactionRepository
                .findByNoteRequestAndUser(request, user)
                .isPresent()) {
            return false;
        }

        RequestReaction reaction = new RequestReaction(request, user);

        reactionRepository.save(reaction);

        return true;
    }
    // Remove a user's reaction from a note request
    public boolean removeReaction(NoteRequest request, UserModel user) {

        if (request == null) {
            return false;
        }

        RequestReaction reaction = reactionRepository
                .findByNoteRequestAndUser(request, user)
                .orElse(null);

        if (reaction == null) {
            return false;
        }

        reactionRepository.delete(reaction);

        return true;
    }
    // Get the total number of reactions for a request
    public long getReactionCount(NoteRequest request) {

        return reactionRepository.countByNoteRequest(request);
    }
    // Check whether a particular user has reacted to a request
    public boolean hasUserReacted(NoteRequest request, UserModel user) {

        return reactionRepository
                .findByNoteRequestAndUser(request, user)
                .isPresent();
    }

    // Fulfil a request and notify its creator and interested students
    public boolean fulfilRequest(
            NoteRequest request,
            Note uploadedNote,
            UserModel uploader) {

        if (request == null || !"OPEN".equals(request.getStatus())) {
            return false;
        }

        // Change request status
        request.setStatus("FULFILLED");
        noteRequestRepository.save(request);

        // Use a Set to prevent duplicate notifications
        Set<Long> notifiedUserIds = new HashSet<>();

        // Notify the original requester
        UserModel requester = request.getRequester();

        if (requester != null) {
            notifiedUserIds.add(requester.getId());

            if (!requester.getId().equals(uploader.getId())) {
                notificationService.createNotification(
                        requester,
                        uploader,
                        "REQUEST_FULFILLED",
                        uploader.getFirstName()
                                + " uploaded a note for your request: "
                                + request.getTitle(),
                        uploadedNote
                );
            }
        }

        // Notify everyone who reacted
        List<RequestReaction> reactions =
                reactionRepository.findByNoteRequest(request);

        for (RequestReaction reaction : reactions) {

            UserModel interestedUser = reaction.getUser();

            if (interestedUser == null) {
                continue;
            }

            // Prevent duplicate notifications
            if (!notifiedUserIds.add(interestedUser.getId())) {
                continue;
            }

            // Don't notify the uploader
            if (interestedUser.getId().equals(uploader.getId())) {
                continue;
            }

            notificationService.createNotification(
                    interestedUser,
                    uploader,
                    "REQUEST_FULFILLED",
                    uploader.getFirstName()
                            + " uploaded a note for a request you reacted to: "
                            + request.getTitle(),
                    uploadedNote
            );
        }

        return true;
    }
    @Transactional

    public int fulfilMatchingRequests(Note uploadedNote, UserModel uploader) {

        if (uploadedNote == null || uploader == null) {
            return 0;
        }

        List<NoteRequest> openRequests =
                noteRequestRepository.findByStatusOrderByCreatedAtDesc("OPEN");

        int fulfilledCount = 0;

        for (NoteRequest request : openRequests) {

            boolean matches =
                    sameText(request.getSubject(), uploadedNote.getSubject())
                            && sameText(request.getTopic(), uploadedNote.getTopic())
                            && Objects.equals(request.getAcademicYear(), uploadedNote.getAcademicYear())
                            && Objects.equals(request.getSemester(), uploadedNote.getSemester());

            if (matches) {
                boolean fulfilled = fulfilRequest(request, uploadedNote, uploader);

                if (fulfilled) {
                    fulfilledCount++;
                }
            }
        }

        return fulfilledCount;
    }

    private boolean sameText(String first, String second) {

        if (first == null || second == null) {
            return false;
        }

        return first.trim().equalsIgnoreCase(second.trim());
    }
    public boolean closeRequest(NoteRequest request, UserModel user) {

        if (request == null || user == null) {
            return false;
        }

        if (!request.getRequester().getId().equals(user.getId())) {
            return false;
        }

        if (!"OPEN".equalsIgnoreCase(request.getStatus())) {
            return false;
        }

        request.setStatus("CLOSED");
        noteRequestRepository.save(request);

        return true;
    }
}
