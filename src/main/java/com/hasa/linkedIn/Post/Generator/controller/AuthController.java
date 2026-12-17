package com.hasa.linkedIn.Post.Generator.controller;

import com.hasa.linkedIn.Post.Generator.config.JwtUtil;
import com.hasa.linkedIn.Post.Generator.model.User;
import com.hasa.linkedIn.Post.Generator.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private static final String LINKEDIN_TOKEN_URL = "https://www.linkedin.com/oauth/v2/accessToken";
    private static final String LINKEDIN_USERINFO_URL = "https://api.linkedin.com/v2/userinfo";
    private static final String FRONTEND_CALLBACK = "http://localhost:5173/oauth-callback";

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${linkedin.client.id}")
    private String clientId;

    @Value("${linkedin.client.secret}")
    private String clientSecret;

    @Value("${linkedin.redirect.uri}")
    private String redirectUri;

    public AuthController(UserRepository userRepository, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/auth/linkedin/login")
    public ResponseEntity<Void> login() {
        String scope = URLEncoder.encode("openid profile email w_member_social", StandardCharsets.UTF_8);

        String url = "https://www.linkedin.com/oauth/v2/authorization"
                + "?response_type=code"
                + "&client_id=" + clientId
                + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
                + "&scope=" + scope;

        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", url)
                .build();
    }

    @PostMapping("/auth/linkedin")
    public ResponseEntity<?> handleLinkedInCallback(@RequestBody Map<String, String> request) {
        try {
            String code = request.get("code");
            if (code == null || code.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Authorization code is required"));
            }

            String accessToken = exchangeCodeForAccessToken(code);
            if (accessToken == null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Failed to exchange authorization code for access token"));
            }

            Map<String, Object> profile = fetchLinkedInProfile(accessToken);
            if (profile == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Failed to fetch LinkedIn user profile"));
            }

            User user = upsertUserFromProfile(profile, accessToken);
            String jwtToken = jwtUtil.generateToken(user.getId(), user.getEmail());

            Map<String, Object> response = new HashMap<>();
            response.put("token", jwtToken);
            response.put("user", Map.of(
                    "id", user.getId(),
                    "name", user.getName(),
                    "email", user.getEmail(),
                    "profilePicture", user.getProfilePicture() != null ? user.getProfilePicture() : "",
                    "linkedinId", user.getLinkedinUserId()));

            logger.info("Authenticated user via LinkedIn OAuth: {}", user.getEmail());
            return ResponseEntity.ok(response);

        } catch (RestClientException e) {
            logger.error("LinkedIn API communication failed", e);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "error", "Failed to communicate with LinkedIn OAuth servers",
                    "details", e.getMessage()));
        } catch (Exception e) {
            logger.error("Unexpected error during LinkedIn OAuth", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "error", "An unexpected error occurred during authentication",
                    "details", e.getMessage()));
        }
    }

    @GetMapping("/login/oauth2/code/linkedin")
    public ResponseEntity<?> legacyCallback(@RequestParam String code) {
        try {
            String accessToken = exchangeCodeForAccessToken(code);
            if (accessToken == null) {
                return redirectWithError("token_exchange_failed");
            }

            Map<String, Object> profile = fetchLinkedInProfile(accessToken);
            if (profile == null) {
                return redirectWithError("profile_fetch_failed");
            }

            User user = upsertUserFromProfile(profile, accessToken);
            String jwtToken = jwtUtil.generateToken(user.getId(), user.getEmail());
            String frontendUrl = FRONTEND_CALLBACK + "?token="
                    + URLEncoder.encode(jwtToken, StandardCharsets.UTF_8);

            return ResponseEntity.status(HttpStatus.FOUND)
                    .header("Location", frontendUrl)
                    .build();

        } catch (Exception e) {
            logger.error("OAuth callback error", e);
            return redirectWithError(e.getMessage());
        }
    }

    @GetMapping("/auth/me")
    public ResponseEntity<?> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                        "error", "Missing or invalid authorization header"));
            }

            String token = authHeader.substring(7);
            if (!jwtUtil.validateToken(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                        "error", "Invalid or expired token"));
            }

            Long userId = jwtUtil.extractUserId(token);
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
            }

            User user = userOptional.get();
            return ResponseEntity.ok(Map.of(
                    "id", user.getId(),
                    "name", user.getName(),
                    "email", user.getEmail(),
                    "profilePicture", user.getProfilePicture() != null ? user.getProfilePicture() : "",
                    "linkedinId", user.getLinkedinUserId() != null ? user.getLinkedinUserId() : ""));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "error", "Token verification failed",
                    "details", e.getMessage()));
        }
    }

    private String exchangeCodeForAccessToken(String code) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String body = "grant_type=authorization_code"
                + "&code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
                + "&client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                + "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8);

        ResponseEntity<Map> tokenResponse = restTemplate.postForEntity(
                LINKEDIN_TOKEN_URL,
                new HttpEntity<>(body, headers),
                Map.class);

        if (!tokenResponse.getStatusCode().is2xxSuccessful() || tokenResponse.getBody() == null) {
            logger.error("LinkedIn token exchange failed with status {}", tokenResponse.getStatusCode());
            return null;
        }

        String accessToken = (String) tokenResponse.getBody().get("access_token");
        if (accessToken == null || accessToken.isBlank()) {
            logger.error("LinkedIn token response did not include access_token");
            return null;
        }

        return accessToken;
    }

    private Map<String, Object> fetchLinkedInProfile(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        ResponseEntity<Map> profileResponse = restTemplate.exchange(
                LINKEDIN_USERINFO_URL,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                Map.class);

        if (!profileResponse.getStatusCode().is2xxSuccessful() || profileResponse.getBody() == null) {
            logger.error("LinkedIn profile fetch failed with status {}", profileResponse.getStatusCode());
            return null;
        }

        Map<String, Object> profile = profileResponse.getBody();
        if (profile.get("sub") == null || profile.get("email") == null) {
            logger.error("LinkedIn profile response was missing required fields");
            return null;
        }

        return profile;
    }

    private User upsertUserFromProfile(Map<String, Object> profile, String accessToken) {
        String linkedinId = (String) profile.get("sub");
        String email = (String) profile.get("email");
        String name = (String) profile.get("name");
        String picture = (String) profile.getOrDefault("picture", null);

        Optional<User> optionalUser = userRepository.findByEmail(email);
        User user;

        if (optionalUser.isPresent()) {
            user = optionalUser.get();
            user.setLinkedinUserId(linkedinId);
            user.setLinkedinConnected(true);
            if (picture != null) {
                user.setProfilePicture(picture);
            }
        } else {
            user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setLinkedinUserId(linkedinId);
            user.setLinkedinConnected(true);
            user.setProfilePicture(picture);
            user.setPassword("");
        }

        user.setLinkedinAccessToken(accessToken);
        return userRepository.save(user);
    }

    private ResponseEntity<?> redirectWithError(String error) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", FRONTEND_CALLBACK + "?error="
                        + URLEncoder.encode(error, StandardCharsets.UTF_8))
                .build();
    }
}
