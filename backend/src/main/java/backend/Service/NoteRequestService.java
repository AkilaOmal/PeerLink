
package backend.Service;

import backend.Model.NoteRequest;
import backend.Model.UserModel;
import backend.Model.RequestReaction;
import backend.Model.Note;
import backend.Repository.NoteRequestRepository;
import backend.Repository.RequestReactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;
import java.util.Optional;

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
    public NoteRequest createRequest(NoteRequest request, UserModel user) {

        request.setRequester(user);
        request.setStatus("OPEN");

        return noteRequestRepository.save(request);
    }

    // Get open requests belonging to other users
    public List<NoteRequest> getOpenRequests(UserModel currentUser) {

        return noteRequestRepository
                .findByStatusAndRequester_IdNotOrderByCreatedAtDesc(
                        "OPEN",
                        currentUser.getId()
                );
    }

    // Get requests created by the logged-in user
    public List<NoteRequest> getMyRequests(UserModel user) {

        return noteRequestRepository
                .findByRequesterOrderByCreatedAtDesc(user);
    }

    // Get a request using its ID
    public NoteRequest getRequestById(Long id) {

        return noteRequestRepository.findById(id).orElse(null);
    }

    // Add a reaction to a request
    public boolean addReaction(NoteRequest request, UserModel user) {

        if (request == null || !"OPEN".equals(request.getStatus())) {
            return false;
        }

        // Request creators cannot react to their own requests.
        if (request.getRequester().getId().equals(user.getId())) {
            return false;
        }

        Optional<RequestReaction> existingReaction =
                reactionRepository.findByNoteRequestAndUser(request, user);

        if (existingReaction.isPresent()) {
            return false;
        }

        RequestReaction reaction = new RequestReaction(request, user);

        reactionRepository.save(reaction);

        return true;
    }

    // Remove a reaction from a request
    public boolean removeReaction(NoteRequest request, UserModel user) {

        if (request == null) {
            return false;
        }

        Optional<RequestReaction> existingReaction =
                reactionRepository.findByNoteRequestAndUser(request, user);

        if (existingReaction.isEmpty()) {
            return false;
        }

        reactionRepository.deleteByNoteRequestAndUser(request, user);

        return true;
    }

    // Get the number of reactions
    public long getReactionCount(NoteRequest request) {

        return reactionRepository.countByNoteRequest(request);
    }

    // Check whether a user has reacted
    public boolean hasUserReacted(NoteRequest request, UserModel user) {

        return reactionRepository
                .findByNoteRequestAndUser(request, user)
                .isPresent();
    }

    // Fulfil a request and notify relevant users
    @Transactional
    public boolean fulfilRequest(
            NoteRequest request,
            Note uploadedNote,
            UserModel uploader) {

        if (request == null || !"OPEN".equals(request.getStatus())) {
            return false;
        }

        // Update request status
        request.setStatus("FULFILLED");
        noteRequestRepository.save(request);

        // Prevent duplicate notifications
        Set<Long> notifiedUserIds = new HashSet<>();

        UserModel requester = request.getRequester();

        // Notify the original requester
        if (requester != null) {

            notifiedUserIds.add(requester.getId());

            if (!requester.getId().equals(uploader.getId())) {

                notificationService.createRequestNotification(
                        requester,
                        uploader,
                        "REQUEST_FULFILLED",
                        uploader.getFirstName()
                                + " uploaded a note for your request: "
                                + request.getTitle(),
                        request
                );
            }
        }

        // Get users who currently reacted to this request
        List<RequestReaction> reactions =
                reactionRepository.findByNoteRequest(request);

        for (RequestReaction reaction : reactions) {

            UserModel interestedUser = reaction.getUser();

            if (interestedUser == null) {
                continue;
            }

            // Skip duplicate recipients
            if (!notifiedUserIds.add(interestedUser.getId())) {
                continue;
            }

            // Do not notify the uploader
            if (interestedUser.getId().equals(uploader.getId())) {
                continue;
            }

            notificationService.createRequestNotification(
                    interestedUser,
                    uploader,
                    "REQUEST_FULFILLED",
                    uploader.getFirstName()
                            + " uploaded a note for a request you reacted to: "
                            + request.getTitle(),
                    request
            );
        }

        return true;
    }

    // Automatically fulfil matching open requests
    @Transactional
    public int fulfilMatchingRequests(
            Note uploadedNote,
            UserModel uploader) {

        List<NoteRequest> openRequests =
                noteRequestRepository
                        .findByStatusOrderByCreatedAtDesc("OPEN");

        int fulfilledCount = 0;

        for (NoteRequest request : openRequests) {

            boolean sameSubject = sameText(
                    request.getSubject(),
                    uploadedNote.getSubject()
            );

            boolean sameTopic = sameText(
                    request.getTopic(),
                    uploadedNote.getTopic()
            );

            boolean sameYear = Objects.equals(
                    request.getAcademicYear(),
                    uploadedNote.getAcademicYear()
            );

            boolean sameSemester = Objects.equals(
                    request.getSemester(),
                    uploadedNote.getSemester()
            );

            if (sameSubject && sameTopic && sameYear && sameSemester) {

                boolean fulfilled = fulfilRequest(
                        request,
                        uploadedNote,
                        uploader
                );

                if (fulfilled) {
                    fulfilledCount++;
                }
            }
        }

        return fulfilledCount;
    }

    // Compare text without case or surrounding-space differences
    private boolean sameText(String first, String second) {

        if (first == null || second == null) {
            return false;
        }

        return first.trim().equalsIgnoreCase(second.trim());
    }

    // Close a request
    public boolean closeRequest(NoteRequest request, UserModel user) {

        if (request == null) {
            return false;
        }

        if (!request.getRequester().getId().equals(user.getId())) {
            return false;
        }

        if (!"OPEN".equals(request.getStatus())) {
            return false;
        }

        request.setStatus("CLOSED");

        noteRequestRepository.save(request);

        return true;
    }
}
