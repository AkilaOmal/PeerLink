package backend.Service;

import backend.Model.CoursePayment;
import backend.Model.UserModel;
import backend.Model.VideoModel;
import backend.Repository.CoursePaymentRepository;
import backend.Repository.UserRepository;
import backend.Repository.VideoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class CoursePaymentService {
    private final CoursePaymentRepository coursePaymentRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;

    public CoursePaymentService(
            CoursePaymentRepository coursePaymentRepository,
            VideoRepository videoRepository,
            UserRepository userRepository
    ) {
        this.coursePaymentRepository = coursePaymentRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
    }

    public CoursePayment recordPurchase(Long buyerId, Long videoId) {
        return coursePaymentRepository.findByBuyerIdAndVideoId(buyerId, videoId)
                .orElseGet(() -> createPurchase(buyerId, videoId));
    }

    @Transactional(readOnly = true)
    public List<CoursePayment> findPaymentsForUser(Long userId) {
        return coursePaymentRepository.findByOwnerIdOrBuyerIdOrderByPurchasedAtDesc(userId, userId);
    }

    private CoursePayment createPurchase(Long buyerId, Long videoId) {
        VideoModel video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lesson not found."));
        UserModel buyer = userRepository.findById(buyerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Log in to buy this lesson."));
        UserModel owner = video.getUploadedBy();

        BigDecimal amount = video.getPrice();
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only paid lessons can be purchased.");
        }
        if (owner.getId().equals(buyerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot purchase your own lesson.");
        }

        CoursePayment payment = new CoursePayment();
        payment.setVideoId(video.getId());
        payment.setOwnerId(owner.getId());
        payment.setBuyerId(buyer.getId());
        payment.setLessonTitle(
                video.getOriginalFileName() == null || video.getOriginalFileName().isBlank()
                        ? video.getSubject()
                        : video.getOriginalFileName()
        );
        payment.setSubject(video.getSubject());
        payment.setOwnerName(formatName(owner));
        payment.setOwnerEmail(owner.getEmail());
        payment.setBuyerName(formatName(buyer));
        payment.setBuyerEmail(buyer.getEmail());
        payment.setAmount(amount);
        payment.setPurchasedAt(LocalDateTime.now());
        return coursePaymentRepository.save(payment);
    }

    private String formatName(UserModel user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
