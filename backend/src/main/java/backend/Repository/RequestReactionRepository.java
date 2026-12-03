
package backend.Repository;

import backend.Model.NoteRequest;
import backend.Model.RequestReaction;
import backend.Model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RequestReactionRepository
        extends JpaRepository<RequestReaction, Long> {

    Optional<RequestReaction> findByNoteRequestAndUser(
            NoteRequest noteRequest,
            UserModel user
    );

    List<RequestReaction> findByNoteRequest(NoteRequest noteRequest);

    long countByNoteRequest(NoteRequest noteRequest);

    void deleteByNoteRequestAndUser(
            NoteRequest noteRequest,
            UserModel user
    );
}
