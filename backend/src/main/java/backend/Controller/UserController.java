
package backend.Controller;

import backend.Model.UserModel;
import backend.Model.RememberToken;
import backend.Repository.UserRepository;
import backend.Repository.RememberTokenRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.security.MessageDigest;
import java.security.SecureRandom;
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
    private static final int REMEMBER_SECONDS = 30 * 24 * 60 * 60;

    @Autowired
    public UserRepository userRepository;

    @Autowired
    private RememberTokenRepository rememberTokenRepository;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @PostMapping("/user")
    public ResponseEntity<?> createUser(@RequestBody UserModel newUser) {

        if (!userRepository.findAllByEmail(newUser.getEmail()).isEmpty()) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("This email is already registered.");
        }

        newUser.setRole("USER");

        UserModel savedUser = userRepository.save(newUser);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedUser);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            HttpSession session) {

        if (request.email() == null || request.password() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return userRepository.findAllByEmail(request.email()).stream()
                .filter(user -> Objects.equals(user.getPassword(), request.password()))
                .findFirst()
                .map(user -> {

                    // Remove any previous remember token from this browser
                    clearRememberCookie(httpRequest, httpResponse);

                    session.setAttribute("userId", user.getId());
                    session.setAttribute("userRole", user.getRole());

                    if (Boolean.TRUE.equals(request.rememberMe())) {
                        String rawToken = generateToken();

                        RememberToken token = new RememberToken();
                        token.setTokenHash(hashToken(rawToken));
                        token.setUser(user);
                        token.setExpiresAt(
                                LocalDateTime.now().plusDays(REMEMBER_DAYS)
                        );

                        rememberTokenRepository.save(token);

                        addRememberCookie(httpResponse, rawToken);

                        session.setMaxInactiveInterval(REMEMBER_SECONDS);
                    }

                    return ResponseEntity.ok(
                            new LoginResponse(user.getId(), user.getRole())
                    );
                })
                .orElseGet(() ->
                        ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
                );
    }

    @GetMapping("/session")
    public ResponseEntity<?> checkSession(
            HttpServletRequest request,
            HttpServletResponse response) {

        HttpSession session = request.getSession(false);

        // First check the normal login session
        if (session != null) {
            Long userId = (Long) session.getAttribute("userId");
            String userRole = (String) session.getAttribute("userRole");

            if (userId != null && userRole != null) {
                return ResponseEntity.ok(
                        new LoginResponse(userId, userRole)
                );
            }
        }

        // If there is no active session, check the Remember Me cookie
        String rawToken = getRememberCookie(request);

        if (rawToken == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Not logged in.");
        }

        String tokenHash = hashToken(rawToken);

        var savedToken = rememberTokenRepository.findByTokenHash(tokenHash);

        if (savedToken.isEmpty()) {
            clearRememberCookie(request, response);

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Remember Me token is invalid.");
        }

        RememberToken token = savedToken.get();

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            rememberTokenRepository.delete(token);
            clearRememberCookie(request, response);

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Remember Me token has expired.");
        }

        UserModel user = token.getUser();

        // Restore the login session
        HttpSession newSession = request.getSession(true);

        newSession.setAttribute("userId", user.getId());
        newSession.setAttribute("userRole", user.getRole());
        newSession.setMaxInactiveInterval(REMEMBER_SECONDS);

        return ResponseEntity.ok(
                new LoginResponse(user.getId(), user.getRole())
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        // Remove the remembered token from the database
        String rawToken = getRememberCookie(request);

        if (rawToken != null) {
            rememberTokenRepository.deleteByTokenHash(hashToken(rawToken));
        }

        // Clear the Remember Me cookie
        clearRememberCookie(request, response);

        // Invalidate the normal login session
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.ok("Logged out successfully.");
    }

    private String generateToken() {
        byte[] randomBytes = new byte[32];
        new SecureRandom().nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = digest.digest(
                    token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            StringBuilder result = new StringBuilder();

            for (byte b : hashedBytes) {
                result.append(String.format("%02x", b));
            }

            return result.toString();

        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash remember token.");
        }
    }

    private String getRememberCookie(HttpServletRequest request) {

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (REMEMBER_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    private void addRememberCookie(
            HttpServletResponse response,
            String token) {

        response.addHeader(
                "Set-Cookie",
                REMEMBER_COOKIE + "=" + token
                        + "; Max-Age=" + REMEMBER_SECONDS
                        + "; Path=/api"
                        + "; HttpOnly"
                        + "; SameSite=Lax"
        );
    }

    private void clearRememberCookie(
            HttpServletRequest request,
            HttpServletResponse response) {

        String existingToken = getRememberCookie(request);

        if (existingToken != null) {
            rememberTokenRepository.deleteByTokenHash(
                    hashToken(existingToken)
            );
        }

        response.addHeader(
                "Set-Cookie",
                REMEMBER_COOKIE + "=; Max-Age=0"
                        + "; Path=/api"
                        + "; HttpOnly"
                        + "; SameSite=Lax"
        );
    }

    public record LoginRequest(
            String email,
            String password,
            Boolean rememberMe
    ) {}

    public record LoginResponse(Long id, String role) {}
}
