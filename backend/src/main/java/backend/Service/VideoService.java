
package backend.Service;

import backend.Exception.UserNotFoundException;
import backend.Exception.VideoUploadException;
import backend.Model.UserModel;
import backend.Model.VideoModel;
import backend.Repository.UserRepository;
import backend.Repository.VideoRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class VideoService {

    private static final long MAX_VIDEO_SIZE = 100L * 1024 * 1024;

    private static final BigDecimal MAX_VIDEO_PRICE =
            new BigDecimal("99999999.99");

    private static final int MAX_DESCRIPTION_LENGTH = 5000;

    private static final Set<String> ALLOWED_SUBJECTS = Set.of(
            "Computer Science",
            "Software Engineering",
            "Information Systems",
            "Object-Oriented Programming (OOP)",
            "Data Structures and Algorithms",
            "Database Systems",
            "Computer Networks",
            "Web Development",
            "Other"
    );

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".mp4", ".webm", ".mov", ".avi", ".mkv",
            ".mpeg", ".mpg", ".3gp", ".m4v", ".wmv", ".ogv"
    );

    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final Path uploadDirectory;
    private final SpamPreventionService spamPreventionService;

    public VideoService(
            VideoRepository videoRepository,
            UserRepository userRepository,
            @Value("${app.upload.dir}") String uploadDirectory,
            SpamPreventionService spamPreventionService
    ) {

        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.uploadDirectory = Path.of(uploadDirectory)
                .toAbsolutePath()
                .normalize();
        this.spamPreventionService = spamPreventionService;
    }

    // Upload a video using either a file or a video link.
    public VideoModel upload(
            Long userId,
            String subject,
            String description,
            String source,
            String pricingType,
            BigDecimal price,
            MultipartFile video,
            String videoLink
    ) {

        String normalizedSubject =
                requireText(subject, "Select a subject.", 100);

        if (!ALLOWED_SUBJECTS.contains(normalizedSubject)) {
            throw new VideoUploadException(
                    "Select a subject from the list."
            );
        }

        String normalizedDescription =
                requireText(
                        description,
                        "Enter a video description.",
                        MAX_DESCRIPTION_LENGTH
                );

        BigDecimal normalizedPrice =
                validatePrice(pricingType, price);

        UserModel user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        VideoModel videoModel = new VideoModel();

        videoModel.setSubject(normalizedSubject);
        videoModel.setDescription(normalizedDescription);
        videoModel.setPrice(normalizedPrice);
        videoModel.setUploadedBy(user);
        videoModel.setUploadedAt(LocalDateTime.now());

        // VIDEO FILE UPLOAD
        if ("file".equals(source)) {

            if (videoLink != null && !videoLink.isBlank()) {
                throw new VideoUploadException(
                        "Choose either a video file or a video link, not both."
                );
            }

            return saveVideoFile(videoModel, video);
        }

        // VIDEO LINK SUBMISSION
        if ("link".equals(source)) {

            if (video != null && !video.isEmpty()) {
                throw new VideoUploadException(
                        "Choose either a video file or a video link, not both."
                );
            }

            videoModel.setSource("link");

            String validatedVideoLink =
                    validateVideoLink(videoLink);

            // Generate a fingerprint from the validated URL.
            // Keep the URL's path case intact.
            String linkFingerprint =
                    createExactLinkFingerprint(validatedVideoLink);

            // Maximum 2 successful video link submissions
            // within 10 minutes.
            spamPreventionService.checkRateLimit(
                    userId,
                    "VIDEO_LINK",
                    2,
                    600,
                    "You have submitted too many video links. Please try again in 10 minutes."
            );

            // Prevent the same user from submitting
            // the identical link again within 10 minutes.
            spamPreventionService.checkDuplicate(
                    userId,
                    "VIDEO_LINK",
                    linkFingerprint,
                    600,
                    "You have already submitted this video link."
            );

            videoModel.setVideoLink(validatedVideoLink);

            VideoModel savedVideo =
                    videoRepository.save(videoModel);

            // Record only after successful database saving.
            spamPreventionService.recordSuccessfulAction(
                    userId,
                    "VIDEO_LINK",
                    linkFingerprint
            );

            return savedVideo;
        }

        throw new VideoUploadException(
                "Choose a valid video source."
        );
    }

    // Get all videos.
    public List<VideoModel> findAll() {

        return videoRepository.findAllByOrderByUploadedAtDesc();
    }

    // Get videos uploaded by a particular user.
    public List<VideoModel> findByUploaderId(Long userId) {

        return videoRepository
                .findByUploadedBy_IdOrderByUploadedAtDesc(userId);
    }

    // Find a video using its ID.
    public VideoModel findById(Long id) {

        return videoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Video not found."
                ));
    }

    // Delete a user's video.
    public void delete(Long userId, Long videoId) {

        VideoModel video = findById(videoId);

        if (!video.getUploadedBy().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Lesson not found."
            );
        }

        Path storedFile = null;

        if ("file".equals(video.getSource())
                && video.getStoredFileName() != null) {

            storedFile = uploadDirectory
                    .resolve(video.getStoredFileName())
                    .normalize();

            if (!storedFile.startsWith(uploadDirectory)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lesson not found."
                );
            }
        }

        videoRepository.delete(video);

        if (storedFile != null) {

            try {
                Files.deleteIfExists(storedFile);

            } catch (IOException exception) {

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Lesson metadata was deleted, but its video file could not be removed.",
                        exception
                );
            }
        }
    }

    // Get the physical path of an uploaded video.
    public Path getStoredVideoPath(VideoModel video) {

        if (!"file".equals(video.getSource())
                || video.getStoredFileName() == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "This video has no uploaded file."
            );
        }

        Path storedFile = uploadDirectory
                .resolve(video.getStoredFileName())
                .normalize();

        if (!storedFile.startsWith(uploadDirectory)
                || !Files.isRegularFile(storedFile)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Video file was not found."
            );
        }

        return storedFile;
    }

    // Save and protect an uploaded video file.
    private VideoModel saveVideoFile(
            VideoModel videoModel,
            MultipartFile video
    ) {

        if (video == null || video.isEmpty()) {
            throw new VideoUploadException(
                    "Select a video file."
            );
        }

        if (video.getSize() > MAX_VIDEO_SIZE) {
            throw new VideoUploadException(
                    "The video must be 100 MB or smaller."
            );
        }

        String contentType = video.getContentType();

        if (contentType == null
                || !contentType.toLowerCase(Locale.ROOT).startsWith("video/")) {

            throw new VideoUploadException(
                    "The selected file must be a video."
            );
        }

        String originalFileName =
                getSafeOriginalFileName(video.getOriginalFilename());

        String extension =
                getAllowedExtension(originalFileName);

        String storedFileName =
                UUID.randomUUID() + extension;

        Path destination = uploadDirectory
                .resolve(storedFileName)
                .normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new VideoUploadException(
                    "Invalid video filename."
            );
        }

        // IMPORTANT:
        // Declare the fingerprint outside the first try block.
        // It is also needed when recording the successful upload.
        String videoFingerprint;

        try {

            Files.createDirectories(uploadDirectory);

            // Generate a fingerprint from the actual video content.
            videoFingerprint =
                    spamPreventionService.createFileFingerprint(video);

            // Maximum 2 successful video uploads within 10 minutes.
            spamPreventionService.checkRateLimit(
                    videoModel.getUploadedBy().getId(),
                    "VIDEO_UPLOAD",
                    2,
                    600,
                    "You have uploaded too many videos. Please try again in 10 minutes."
            );

            // Prevent this user from uploading identical content again.
            spamPreventionService.checkFileDuplicate(
                    videoModel.getUploadedBy().getId(),
                    "VIDEO_UPLOAD",
                    videoFingerprint,
                    "You have already uploaded this video."
            );

            // Store the file only after spam checks pass.
            video.transferTo(destination);

        } catch (IOException | IllegalStateException exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store the video file.",
                    exception
            );
        }

        videoModel.setSource("file");
        videoModel.setOriginalFileName(originalFileName);
        videoModel.setStoredFileName(storedFileName);
        videoModel.setContentType(contentType);
        videoModel.setFileSizeBytes(video.getSize());

        try {

            VideoModel savedVideo =
                    videoRepository.save(videoModel);

            // Record the successful upload.
            spamPreventionService.recordSuccessfulAction(
                    videoModel.getUploadedBy().getId(),
                    "VIDEO_UPLOAD",
                    videoFingerprint
            );

            return savedVideo;

        } catch (RuntimeException exception) {

            // Delete the physical file if saving fails.
            try {

                Files.deleteIfExists(destination);

            } catch (IOException cleanupException) {

                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    // Validate the supplied video link.
    private String validateVideoLink(String videoLink) {

        if (videoLink == null
                || videoLink.isBlank()
                || videoLink.length() > 2048) {

            throw new VideoUploadException(
                    "Enter a valid video link."
            );
        }

        URI uri;

        try {

            uri = URI.create(videoLink.trim());

        } catch (IllegalArgumentException exception) {

            throw new VideoUploadException(
                    "Enter a valid video link."
            );
        }

        String scheme = uri.getScheme();

        if (uri.getHost() == null
                || scheme == null
                || (!scheme.equalsIgnoreCase("http")
                && !scheme.equalsIgnoreCase("https"))) {

            throw new VideoUploadException(
                    "The video link must be a valid HTTP or HTTPS URL."
            );
        }

        return uri.toString();
    }

    // Validate the video/course price.
    private BigDecimal validatePrice(
            String pricingType,
            BigDecimal price
    ) {

        if ("free".equals(pricingType)) {

            if (price != null && price.signum() != 0) {
                throw new VideoUploadException(
                        "Free courses cannot have a price."
                );
            }

            return BigDecimal.ZERO;
        }

        if (!"paid".equals(pricingType)
                || price == null
                || price.signum() <= 0) {

            throw new VideoUploadException(
                    "Enter a price greater than zero for paid courses."
            );
        }

        BigDecimal normalizedPrice;

        try {

            normalizedPrice =
                    price.setScale(2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException exception) {

            throw new VideoUploadException(
                    "Course prices can have at most two decimal places."
            );
        }

        if (normalizedPrice.compareTo(MAX_VIDEO_PRICE) > 0) {
            throw new VideoUploadException(
                    "The course price is too high."
            );
        }

        return normalizedPrice;
    }

    // Validate required text values.
    private String requireText(
            String value,
            String message,
            int maxLength
    ) {

        if (value == null
                || value.isBlank()
                || value.trim().length() > maxLength) {

            throw new VideoUploadException(message);
        }

        return value.trim();
    }

    // Safely extract the original filename.
    private String getSafeOriginalFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {
            throw new VideoUploadException(
                    "The video file must have a filename."
            );
        }

        String normalizedName = fileName.replace('\\', '/');

        String safeName = normalizedName.substring(
                normalizedName.lastIndexOf('/') + 1
        );

        if (safeName.length() > 255) {
            throw new VideoUploadException(
                    "The video filename must be 255 characters or fewer."
            );
        }

        return safeName;
    }

    // Check whether the video file extension is supported.
    private String getAllowedExtension(String fileName) {

        int extensionIndex = fileName.lastIndexOf('.');

        if (extensionIndex < 0) {
            throw new VideoUploadException(
                    "Use a supported video file extension."
            );
        }

        String extension = fileName
                .substring(extensionIndex)
                .toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new VideoUploadException(
                    "Use a supported video file extension."
            );
        }

        return extension;
    }

    // Generate an exact SHA-256 fingerprint for a validated video URL.
    private String createExactLinkFingerprint(String validatedLink) {

        try {

            java.security.MessageDigest digest =
                    java.security.MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    validatedLink.trim().getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of().formatHex(hash);

        } catch (java.security.NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Unable to generate video link fingerprint.",
                    exception
            );
        }
    }
}
