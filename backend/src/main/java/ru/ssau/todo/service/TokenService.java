package ru.ssau.todo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.ssau.todo.entity.User;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    @Value("${jwt.secret}")
    private String secret;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String generateAccessToken(User user) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", user.getId());
        payload.put("roles", user.getRoles().stream().map(r -> r.getName()).collect(Collectors.toList()));
        payload.put("iat", System.currentTimeMillis() / 1000);
        payload.put("exp", System.currentTimeMillis() / 1000 + 15 * 60);
        return generateToken(payload);
    }

    public String generateRefreshToken(User user) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", user.getId());
        payload.put("iat", System.currentTimeMillis() / 1000);
        payload.put("exp", System.currentTimeMillis() / 1000 + 7 * 24 * 60 * 60);
        return generateToken(payload);
    }

    private String generateToken(Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json.getBytes(StandardCharsets.UTF_8));

            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] signatureBytes = mac.doFinal(encodedPayload.getBytes(StandardCharsets.UTF_8));

            String encodedSignature = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(signatureBytes);

            return encodedPayload + "." + encodedSignature;

        } catch (Exception e) {
            log.error("Failed to generate token", e);
            throw new RuntimeException("Failed to generate token", e);
        }
    }

    public Map<String, Object> verifyToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid token format");
        }

        String payloadPart = parts[0];
        String signaturePart = parts[1];

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] expectedSignature = mac.doFinal(payloadPart.getBytes(StandardCharsets.UTF_8));
            String expectedSignatureEncoded = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(expectedSignature);

            if (!expectedSignatureEncoded.equals(signaturePart)) {
                throw new IllegalArgumentException("Invalid token signature");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Token verification failed", e);
            throw new IllegalArgumentException("Token verification failed", e);
        }

        try {
            byte[] decoded = Base64.getUrlDecoder().decode(payloadPart);
            String json = new String(decoded, StandardCharsets.UTF_8);

            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(json, Map.class);

            long exp = ((Number) payload.get("exp")).longValue();
            long now = System.currentTimeMillis() / 1000;

            if (now > exp) {
                throw new IllegalArgumentException("Token expired");
            }

            return payload;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Invalid token payload", e);
            throw new IllegalArgumentException("Invalid token payload", e);
        }
    }
}
