package backend;

import backend.Model.UserModel;
import backend.Model.VideoModel;
import backend.Repository.CoursePaymentRepository;
import backend.Repository.UserRepository;
import backend.Repository.VideoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.upload.dir=${java.io.tmpdir}/peerlink-video-upload-tests")
class VideoUploadIntegrationTests {
    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private CoursePaymentRepository coursePaymentRepository;

    @Value("${app.upload.dir}")
    private String uploadDirectory;

    private MockMvc mockMvc;
    private MockHttpSession session;
    private UserModel testUser;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();

        testUser = new UserModel();
        testUser.setFirstName("Video");
        testUser.setLastName("Upload Test");
        testUser.setEmail("video-upload-" + UUID.randomUUID() + "@example.test");
        testUser.setPassword("test-password");
        testUser.setRole("USER");
        testUser = userRepository.save(testUser);

        MvcResult loginResult = mockMvc.perform(post("/api/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + testUser.getEmail()
                                + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);
    }

    @AfterEach
    void cleanUp() throws Exception {
        if (testUser == null || testUser.getId() == null) {
            return;
        }

        coursePaymentRepository.deleteAll(
                coursePaymentRepository.findByOwnerIdOrBuyerIdOrderByPurchasedAtDesc(
                        testUser.getId(),
                        testUser.getId()
                )
        );
        for (VideoModel video : videoRepository.findAll()) {
            if (video.getUploadedBy().getId().equals(testUser.getId())) {
                if (video.getStoredFileName() != null) {
                    Files.deleteIfExists(Path.of(uploadDirectory).resolve(video.getStoredFileName()));
                }
                videoRepository.delete(video);
            }
        }
        userRepository.delete(testUser);
    }

    @Test
    void authenticatedUserCanUploadVideoAndSaveMetadata() throws Exception {
        MockMultipartFile videoFile = new MockMultipartFile(
                "video",
                "lecture.mp4",
                "video/mp4",
                new byte[]{0, 0, 0, 24, 102, 116, 121, 112}
        );

        MvcResult result = mockMvc.perform(multipart("/api/videos")
                        .file(videoFile)
                        .param("subject", "Computer Science")
                        .param("description", "Introduction to algorithms")
                        .param("source", "file")
                        .session(session))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("file"))
                .andExpect(jsonPath("$.subject").value("Computer Science"))
                .andExpect(jsonPath("$.price").value(0.0))
                .andReturn();

        VideoModel savedVideo = videoRepository.findAll().stream()
                .filter(video -> video.getUploadedBy().getId().equals(testUser.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals("Introduction to algorithms", savedVideo.getDescription());
        assertEquals("lecture.mp4", savedVideo.getOriginalFileName());
        assertTrue(Files.exists(Path.of(uploadDirectory).resolve(savedVideo.getStoredFileName())));
        assertTrue(result.getResponse().getContentAsString().contains("\"id\""));

        String catalog = mockMvc.perform(get("/api/videos").session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(catalog.contains("Introduction to algorithms"));

        String myLessons = mockMvc.perform(get("/api/videos/mine").session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(myLessons.contains("Introduction to algorithms"));

        mockMvc.perform(get("/api/videos/{id}/file", savedVideo.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().bytes(videoFile.getBytes()));
    }

    @Test
    void authenticatedUserCanGetTheirProfileWithoutSensitiveFields() throws Exception {
        mockMvc.perform(get("/api/user/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(testUser.getFirstName()))
                .andExpect(jsonPath("$.email").value(testUser.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void profileRequiresAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/api/user/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCanSaveVideoLink() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Software Engineering")
                        .param("description", "Architecture lecture")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/lecture")
                        .session(session))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("link"))
                .andExpect(jsonPath("$.videoLink").value("https://example.com/lecture"))
                .andExpect(jsonPath("$.price").value(0.0));
    }

    @Test
    void authenticatedUserCanUploadPaidCourseWithPrice() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Software Engineering")
                        .param("description", "Paid architecture lecture")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/paid-lecture")
                        .param("pricingType", "paid")
                        .param("price", "12.50")
                        .session(session))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(12.5));

        VideoModel savedVideo = videoRepository.findAll().stream()
                .filter(video -> video.getUploadedBy().getId().equals(testUser.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, savedVideo.getPrice().compareTo(new BigDecimal("12.50")));
    }

    @Test
    void paidCourseRequiresPositivePrice() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Software Engineering")
                        .param("description", "Invalid paid lecture")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/invalid-paid-lecture")
                        .param("pricingType", "paid")
                        .param("price", "0")
                        .session(session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Enter a price greater than zero for paid courses."));
    }

    @Test
    void uploadRequiresLoginSession() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Computer Science")
                        .param("description", "Unauthenticated upload")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/lecture"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadRejectsSubjectsOutsideTheDropdown() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Unlisted subject")
                        .param("description", "Invalid subject test")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/lecture")
                        .session(session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Select a subject from the list."));
    }

    @Test
    void uploadRejectsNonVideoFiles() throws Exception {
        MockMultipartFile textFile = new MockMultipartFile(
                "video",
                "notes.txt",
                "text/plain",
                "not a video".getBytes()
        );

        mockMvc.perform(multipart("/api/videos")
                        .file(textFile)
                        .param("subject", "Computer Science")
                        .param("description", "Invalid file type test")
                        .param("source", "file")
                        .session(session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The selected file must be a video."));
    }

    @Test
    void ownerCanDeleteUploadedFileAndMetadata() throws Exception {
        MockMultipartFile videoFile = new MockMultipartFile(
                "video",
                "delete-me.mp4",
                "video/mp4",
                new byte[]{0, 0, 0, 24, 102, 116, 121, 112}
        );
        mockMvc.perform(multipart("/api/videos")
                        .file(videoFile)
                        .param("subject", "Computer Science")
                        .param("description", "Delete test video")
                        .param("source", "file")
                        .session(session))
                .andExpect(status().isCreated());

        VideoModel uploadedVideo = videoRepository.findAll().stream()
                .filter(video -> video.getUploadedBy().getId().equals(testUser.getId()))
                .findFirst()
                .orElseThrow();
        Path storedFile = Path.of(uploadDirectory).resolve(uploadedVideo.getStoredFileName());
        assertTrue(Files.exists(storedFile));

        mockMvc.perform(delete("/api/videos/{id}", uploadedVideo.getId()).session(session))
                .andExpect(status().isNoContent());

        assertFalse(videoRepository.existsById(uploadedVideo.getId()));
        assertFalse(Files.exists(storedFile));
    }

    @Test
    void anotherUserCannotDeleteSomeoneElsesLesson() throws Exception {
        mockMvc.perform(multipart("/api/videos")
                        .param("subject", "Computer Science")
                        .param("description", "Owned link test")
                        .param("source", "link")
                        .param("videoLink", "https://example.com/owned-lesson")
                        .session(session))
                .andExpect(status().isCreated());

        VideoModel uploadedVideo = videoRepository.findAll().stream()
                .filter(video -> video.getUploadedBy().getId().equals(testUser.getId()))
                .findFirst()
                .orElseThrow();

        UserModel otherUser = new UserModel();
        otherUser.setFirstName("Other");
        otherUser.setLastName("Test");
        otherUser.setEmail("video-delete-" + UUID.randomUUID() + "@example.test");
        otherUser.setPassword("test-password");
        otherUser.setRole("USER");
        otherUser = userRepository.save(otherUser);

        try {
            MvcResult loginResult = mockMvc.perform(post("/api/login")
                            .contentType("application/json")
                            .content("{\"email\":\"" + otherUser.getEmail()
                                    + "\",\"password\":\"test-password\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            MockHttpSession otherSession = (MockHttpSession) loginResult.getRequest().getSession(false);
            assertNotNull(otherSession);

            mockMvc.perform(delete("/api/videos/{id}", uploadedVideo.getId()).session(otherSession))
                    .andExpect(status().isNotFound());
            assertTrue(videoRepository.existsById(uploadedVideo.getId()));
        } finally {
            userRepository.delete(otherUser);
        }
    }

    @Test
    void buyerCanRecordDemoPurchaseAndLessonOwnerCanSeeEarnings() throws Exception {
        UserModel owner = createUser("course-owner");
        VideoModel paidVideo = createPaidVideo(owner, new BigDecimal("19.99"));
        MockHttpSession ownerSession = loginAs(owner);

        try {
            mockMvc.perform(post("/api/payments")
                            .contentType("application/json")
                            .content("{\"videoId\":" + paidVideo.getId() + "}")
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lessonTitle").value("Paid lesson"))
                    .andExpect(jsonPath("$.amount").value(19.99))
                    .andExpect(jsonPath("$.ownerId").value(owner.getId()));
            Long savedPaymentId = coursePaymentRepository
                    .findByBuyerIdAndVideoId(testUser.getId(), paidVideo.getId())
                    .orElseThrow()
                    .getId();

            mockMvc.perform(post("/api/payments")
                            .contentType("application/json")
                            .content("{\"videoId\":" + paidVideo.getId() + "}")
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(savedPaymentId));

            mockMvc.perform(get("/api/payments/mine").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].ownerName").value("Course Owner"))
                    .andExpect(jsonPath("$[0].ownerEmail").value(owner.getEmail()));

            mockMvc.perform(get("/api/payments/mine").session(ownerSession))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].buyerName")
                            .value(testUser.getFirstName() + " " + testUser.getLastName()))
                    .andExpect(jsonPath("$[0].lessonTitle").value("Paid lesson"))
                    .andExpect(jsonPath("$[0].amount").value(19.99));

            assertEquals(
                    1L,
                    coursePaymentRepository.findByBuyerIdAndVideoId(testUser.getId(), paidVideo.getId()).stream().count()
            );
        } finally {
            coursePaymentRepository.findByBuyerIdAndVideoId(testUser.getId(), paidVideo.getId())
                    .ifPresent(coursePaymentRepository::delete);
            videoRepository.delete(paidVideo);
            userRepository.delete(owner);
        }
    }

    @Test
    void purchasesRequireLoginAndCannotBeMadeForFreeOrOwnLessons() throws Exception {
        mockMvc.perform(get("/api/payments/mine"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/payments")
                        .contentType("application/json")
                        .content("{\"videoId\":1}"))
                .andExpect(status().isUnauthorized());

        VideoModel freeVideo = createPaidVideo(testUser, BigDecimal.ZERO);
        VideoModel paidVideo = createPaidVideo(testUser, new BigDecimal("10.00"));
        try {
            mockMvc.perform(post("/api/payments")
                            .contentType("application/json")
                            .content("{\"videoId\":" + freeVideo.getId() + "}")
                            .session(session))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(post("/api/payments")
                            .contentType("application/json")
                            .content("{\"videoId\":" + paidVideo.getId() + "}")
                            .session(session))
                    .andExpect(status().isBadRequest());
        } finally {
            videoRepository.delete(freeVideo);
            videoRepository.delete(paidVideo);
        }
    }

    @Test
    void paymentEndpointAllowsCredentialedBrowserRequestsFromFrontend() throws Exception {
        mockMvc.perform(options("/api/payments")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(content().string(""))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    private UserModel createUser(String prefix) {
        UserModel user = new UserModel();
        user.setFirstName("Course");
        user.setLastName("Owner");
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@example.test");
        user.setPassword("test-password");
        user.setRole("USER");
        return userRepository.save(user);
    }

    private MockHttpSession loginAs(UserModel user) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + user.getEmail()
                                + "\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession userSession = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(userSession);
        return userSession;
    }

    private VideoModel createPaidVideo(UserModel owner, BigDecimal price) {
        VideoModel video = new VideoModel();
        video.setSubject("Computer Science");
        video.setDescription("Paid course integration test");
        video.setSource("link");
        video.setVideoLink("https://example.com/paid-course");
        video.setOriginalFileName("Paid lesson");
        video.setPrice(price);
        video.setUploadedAt(LocalDateTime.now());
        video.setUploadedBy(owner);
        return videoRepository.save(video);
    }
}
