
package backend.Controller;

import backend.Model.UserModel;
import backend.Model.RememberToken;
import backend.Repository.UserRepository;
import backend.Repository.RememberTokenRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Objects;

@RestController
@CrossOrigin(
        origins = "http://localhost:5173",
        allowCredentials = "true"
)
@RequestMapping("/api")
public class UserController {

    private static final String REMEMBER_COOKIE = "PEERLINK_REMEMBER";
    private static final int REMEMBER_DAYS = 30;

    @Autowired
    public UserRepository userRepository;

    @Autowired
    private RememberTokenRepository rememberTokenRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @PostMapping("/user")
    public UserModel createUser(@RequestBody UserModel newUser) {
        newUser.setRole("USER");
        return userRepository.save(newUser);
    }

    @GetMapping("/user/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(user -> {
                    user.setPassword(null);
                    return ResponseEntity.ok(user);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        if (request.email() == null || request.password() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return userRepository.findAllByEmail(request.email()).stream()
                .filter(user ->
                        Objects.equals(user.getPassword(), request.password())
                )
                .findFirst()
                .map(user -> {
                    HttpSession session = servletRequest.getSession(true);
                    session.setAttribute("userId", user.getId());

                    ResponseCookie.ResponseCookieBuilder cookie =
                            ResponseCookie.from(REMEMBER_COOKIE, "")
                                    .httpOnly(true)
                                    .secure(false)
                                    .path("/api")
                                    .sameSite("Lax");

                    if (Boolean.TRUE.equals(request.rememberMe())) {
                        byte[] randomBytes = new byte[32];
                        secureRandom.nextBytes(randomBytes);

                        String rawToken = Base64.getUrlEncoder()
                                .withoutPadding()
                                .encodeToString(randomBytes);

                        RememberToken rememberToken = new RememberToken();
                        rememberToken.setTokenHash(hashToken(rawToken));
                        rememberToken.setUser(user);
                        rememberToken.setExpiresAt(
                                LocalDateTime.now().plusDays(REMEMBER_DAYS)
                        );

                        rememberTokenRepository.save(rememberToken);

                        cookie.value(rawToken)
                                .maxAge(Duration.ofDays(REMEMBER_DAYS));
                    } else {
                        cookie.maxAge(Duration.ZERO);
                    }

                    servletResponse.addHeader(
                            "Set-Cookie",
                            cookie.build().toString()
                    );

                    return ResponseEntity.ok(
                            new LoginResponse(user.getId(), user.getRole())
                    );
                })
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
                );
    }

    @GetMapping("/session")
    public ResponseEntity<?> restoreSession(
            HttpServletRequest request,
            @CookieValue(
                    name = REMEMBER_COOKIE,
                    required = false
            ) String rawToken
    ) {
        // An existing session is already authenticated.
        HttpSession session = request.getSession(false);

        if (session != null && session.getAttribute("userId") != null) {
            Long userId = (Long) session.getAttribute("userId");

            return userRepository.findById(userId)
                    .map(user -> ResponseEntity.ok(
                            new LoginResponse(user.getId(), user.getRole())
                    ))
                    .orElseGet(() ->
                            ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
                    );
        }

        // No active session and no Remember Me cookie.
        if (rawToken == null || rawToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Find the saved token using its hash.
        String tokenHash = hashToken(rawToken);

        return rememberTokenRepository.findByTokenHash(tokenHash)
                .filter(token ->
                        token.getExpiresAt().isAfter(LocalDateTime.now())
                )
                .map(token -> {
                    HttpSession newSession = request.getSession(true);
                    UserModel user = token.getUser();

                    newSession.setAttribute("userId", user.getId());

                    return ResponseEntity.ok(
                            new LoginResponse(user.getId(), user.getRole())
                    );
                })
                .orElseGet(() -> {
                    rememberTokenRepository.deleteByTokenHash(tokenHash);
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
                });
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            @CookieValue(
                    name = REMEMBER_COOKIE,
                    required = false
            ) String rawToken
    ) {
        if (rawToken != null && !rawToken.isBlank()) {
            rememberTokenRepository.deleteByTokenHash(hashToken(rawToken));
        }

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        ResponseCookie expiredCookie = ResponseCookie
                .from(REMEMBER_COOKIE, "")
                .httpOnly(true)
                .secure(false)
                .path("/api")
                .sameSite("Lax")
                .maxAge(Duration.ZERO)
                .build();

        response.addHeader("Set-Cookie", expiredCookie.toString());

        return ResponseEntity.ok(
                java.util.Map.of("message", "Logged out successfully")
        );
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (Exception exception) {
            throw new IllegalStateException("Could not hash remember token", exception);
        }
    }

    public record LoginRequest(
            String email,
            String password,
            Boolean rememberMe
    ) {}

    public record LoginResponse(Long id, String role) {}
}
