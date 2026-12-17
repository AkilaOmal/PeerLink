package backend.Repository;

import backend.Model.CoursePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CoursePaymentRepository extends JpaRepository<CoursePayment, Long> {
    Optional<CoursePayment> findByBuyerIdAndVideoId(Long buyerId, Long videoId);

    List<CoursePayment> findByOwnerIdOrBuyerIdOrderByPurchasedAtDesc(Long ownerId, Long buyerId);
}
