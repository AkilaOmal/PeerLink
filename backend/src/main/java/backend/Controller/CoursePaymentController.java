package backend.Controller;

import backend.Model.CoursePayment;
import backend.Service.CoursePaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RequestMapping("/api/payments")
public class CoursePaymentController {
    private final CoursePaymentService coursePaymentService;

    public CoursePaymentController(CoursePaymentService coursePaymentService) {
        this.coursePaymentService = coursePaymentService;
    }

    @PostMapping
    public ResponseEntity<?> recordPurchase(
            @RequestBody PurchaseRequest request,
            HttpServletRequest servletRequest
    ) {
        Long buyerId = getAuthenticatedUserId(servletRequest);
        if (buyerId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Log in to complete this demo purchase."));
        }
        if (request.videoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a lesson to purchase.");
        }

        return ResponseEntity.ok(PaymentResponse.from(
                coursePaymentService.recordPurchase(buyerId, request.videoId())
        ));
    }

    @GetMapping("/mine")
    public ResponseEntity<?> getMyPayments(HttpServletRequest servletRequest) {
        Long userId = getAuthenticatedUserId(servletRequest);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Log in to view your payments."));
        }

        List<PaymentResponse> payments = coursePaymentService.findPaymentsForUser(userId).stream()
                .map(PaymentResponse::from)
                .toList();
        return ResponseEntity.ok(payments);
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object userId = session == null ? null : session.getAttribute("userId");
        return userId instanceof Long authenticatedUserId ? authenticatedUserId : null;
    }

    private record PurchaseRequest(Long videoId) {
    }

    private record PaymentResponse(
            Long id,
            Long videoId,
            Long ownerId,
            Long buyerId,
            String lessonTitle,
            String subject,
            String ownerName,
            String ownerEmail,
            String buyerName,
            String buyerEmail,
            BigDecimal amount,
            LocalDateTime purchasedAt
    ) {
        private static PaymentResponse from(CoursePayment payment) {
            return new PaymentResponse(
                    payment.getId(),
                    payment.getVideoId(),
                    payment.getOwnerId(),
                    payment.getBuyerId(),
                    payment.getLessonTitle(),
                    payment.getSubject(),
                    payment.getOwnerName(),
                    payment.getOwnerEmail(),
                    payment.getBuyerName(),
                    payment.getBuyerEmail(),
                    payment.getAmount(),
                    payment.getPurchasedAt()
            );
        }
    }
}
