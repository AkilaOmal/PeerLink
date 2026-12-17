
package backend.Service;

import backend.Exception.SpamPreventionException;
import backend.Model.SpamActionLog;
import backend.Repository.SpamActionLogRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class SpamPreventionService {

    private final SpamActionLogRepository spamActionLogRepository;

    public SpamPreventionService(
            SpamActionLogRepository spamActionLogRepository
    ) {
        this.spamActionLogRepository = spamActionLogRepository;
    }

    /**
     * Checks how many successful actions a user has performed
     * within the specified time window.
     */
    public void checkRateLimit(
            Long userId,
            String actionType,
            int maximumAttempts,
            long windowSeconds,
            String errorMessage
    ) {

        LocalDateTime cutoff = LocalDateTime.now()
                .minusSeconds(windowSeconds);

        long actionCount =
                spamActionLogRepository
                        .countByUserIdAndActionTypeAndCreatedAtAfter(
                                userId,
                                actionType,
                                cutoff
                        );

        if (actionCount >= maximumAttempts) {
            throw new SpamPreventionException(
                    errorMessage,
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }
    }

    /**
     * Checks whether the same user recently submitted
     * identical content for the same action type.
     */
    public void checkDuplicate(
            Long userId,
            String actionType,
            String fingerprint,
            long windowSeconds,
            String errorMessage
    ) {

        if (fingerprint == null || fingerprint.isBlank()) {
            return;
        }

        LocalDateTime cutoff = LocalDateTime.now()
                .minusSeconds(windowSeconds);

        boolean duplicate =
                spamActionLogRepository
                        .existsByUserIdAndActionTypeAndContentFingerprintAndCreatedAtAfter(
                                userId,
                                actionType,
                                fingerprint,
                                cutoff
                        );

        if (duplicate) {
            throw new SpamPreventionException(
                    errorMessage,
                    HttpStatus.CONFLICT
            );
        }
    }

    /**
     * Records an action only after the original operation
     * has completed successfully.
     */
    public void recordSuccessfulAction(
            Long userId,
            String actionType,
            String fingerprint
    ) {

        SpamActionLog log = new SpamActionLog(
                userId,
                actionType,
                fingerprint
        );

        spamActionLogRepository.save(log);
    }

    /**
     * Generates a SHA-256 fingerprint from text values.
     *
     * Text is trimmed, whitespace is normalized,
     * and letter case is ignored.
     *
     * This is useful for comparing titles, comments,
     * replies, requests and video links.
     */
    public String createTextFingerprint(String... values) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            ByteArrayOutputStream byteStream =
                    new ByteArrayOutputStream();

            try (DataOutputStream dataStream =
                         new DataOutputStream(byteStream)) {

                for (String value : values) {

                    String normalized = normalizeText(value);

                    byte[] bytes = normalized.getBytes(
                            StandardCharsets.UTF_8
                    );

                    dataStream.writeInt(bytes.length);
                    dataStream.write(bytes);
                }
            }

            byte[] hash = digest.digest(byteStream.toByteArray());

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    e
            );
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to generate content fingerprint.",
                    e
            );
        }
    }

    /**
     * Generates a SHA-256 fingerprint directly from a file.
     *
     * The file is read in small chunks instead of loading
     * the entire file into memory.
     */
    public String createFileFingerprint(
            MultipartFile file
    ) throws IOException {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            try (InputStream inputStream = file.getInputStream()) {

                byte[] buffer = new byte[8192];
                int bytesRead;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }

            return HexFormat.of().formatHex(digest.digest());

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available.",
                    e
            );
        }
    }

    /**
     * Normalizes text before fingerprint generation.
     */
    private String normalizeText(String value) {

        if (value == null) {
            return "";
        }

        return value
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
    /**
     * Checks whether this user has previously submitted
     * a file with the same SHA-256 fingerprint.
     */
    public void checkFileDuplicate(
            Long userId,
            String actionType,
            String fingerprint,
            String errorMessage
    ) {

        if (fingerprint == null || fingerprint.isBlank()) {
            return;
        }

        boolean duplicate =
                spamActionLogRepository
                        .existsByUserIdAndActionTypeAndContentFingerprint(
                                userId,
                                actionType,
                                fingerprint
                        );

        if (duplicate) {
            throw new SpamPreventionException(
                    errorMessage,
                    HttpStatus.CONFLICT
            );
        }
    }
}
