
package backend.Repository;

import backend.Model.NoteRequest;
import backend.Model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteRequestRepository
        extends JpaRepository<NoteRequest, Long> {

    List<NoteRequest> findByStatusOrderByCreatedAtDesc(String status);

    List<NoteRequest> findByRequesterOrderByCreatedAtDesc(UserModel requester);
    List<NoteRequest> findByStatusAndRequester_IdNotOrderByCreatedAtDesc(
            String status,
            Long requesterId
    );
}
