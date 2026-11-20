
package backend.Repository;

import backend.Model.RememberToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface RememberTokenRepository
        extends JpaRepository<RememberToken, Long> {

    Optional<RememberToken> findByTokenHash(String tokenHash);

    @Transactional
    void deleteByTokenHash(String tokenHash);
}
