package backend.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "course_payments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_course_payment_buyer_video",
                columnNames = {"buyer_id", "video_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class CoursePayment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "video_id", nullable = false)
    private Long videoId;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "buyer_id", nullable = false)
    private Long buyerId;

    @Column(name = "lesson_title", nullable = false, length = 255)
    private String lessonTitle;

    @Column(nullable = false, length = 100)
    private String subject;

    @Column(name = "owner_name", nullable = false, length = 201)
    private String ownerName;

    @Column(name = "owner_email", nullable = false, length = 255)
    private String ownerEmail;

    @Column(name = "buyer_name", nullable = false, length = 201)
    private String buyerName;

    @Column(name = "buyer_email", nullable = false, length = 255)
    private String buyerEmail;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "purchased_at", nullable = false)
    private LocalDateTime purchasedAt;
}
