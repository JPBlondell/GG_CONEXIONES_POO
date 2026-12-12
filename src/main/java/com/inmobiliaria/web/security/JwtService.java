package com.inmobiliaria.web.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.dominio.Asesor;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Generacion y validacion de tokens JWT firmados con HS256 (HMAC-SHA256) usando JDK + Jackson.
 */
@Service
public class JwtService {

    private static final Logger LOG = LoggerFactory.getLogger(JwtService.class);
    private static final String DEFAULT_DEV_SECRET = "CAMBIAR_ESTE_SECRETO_EN_PRODUCCION_MINIMO_32_CARACTERES_123456";
    private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final byte[] secretBytes;
    private final long expirationSeconds;
    private final ObjectMapper objectMapper;

    public JwtService(
            @Value("${inmobiliaria.jwt.secret:" + DEFAULT_DEV_SECRET + "}") String secret,
            @Value("${inmobiliaria.jwt.expiration-hours:24}") long expirationHours,
            ObjectMapper objectMapper) {
        if (secret == null || secret.trim().length() < 32) {
            throw new IllegalStateException(
                    "inmobiliaria.jwt.secret (INMOBILIARIA_JWT_SECRET) debe tener al menos 32 caracteres.");
        }
        if (DEFAULT_DEV_SECRET.equals(secret.trim())) {
            LOG.warn("Usando INMOBILIARIA_JWT_SECRET por defecto de desarrollo. Cambielo en produccion.");
        }
        this.secretBytes = secret.trim().getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = Math.max(1L, expirationHours) * 3600L;
        this.objectMapper = objectMapper;
    }

    public String generarToken(Asesor asesor) {
        try {
            long now = Instant.now().getEpochSecond();
            long exp = now + expirationSeconds;

            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", asesor.getIdAsesor());
            payload.put("email", asesor.getCorreo());
            payload.put("name", (asesor.getNombres() + " " + asesor.getApellidos()).trim());
            payload.put("iat", now);
            payload.put("exp", exp);

            String headerB64 = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(header));
            String payloadB64 = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerB64 + "." + payloadB64;
            String sigB64 = B64_ENC.encodeToString(hmacSha256(signingInput));
            return signingInput + "." + sigB64;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar el token JWT", e);
        }
    }

    /** Valida firma HS256 y expiracion; devuelve el idAsesor (claim sub) si el token es valido. */
    public Optional<String> validarYObtenerIdAsesor(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            Map<String, Object> header = objectMapper.readValue(B64_DEC.decode(parts[0]), MAP_TYPE);
            if (!"HS256".equals(header.get("alg"))) {
                return Optional.empty();
            }
            byte[] expectedSig = hmacSha256(parts[0] + "." + parts[1]);
            byte[] providedSig = B64_DEC.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, providedSig)) {
                return Optional.empty();
            }
            Map<String, Object> payload = objectMapper.readValue(B64_DEC.decode(parts[1]), MAP_TYPE);
            Object expObj = payload.get("exp");
            if (!(expObj instanceof Number expNum)) {
                return Optional.empty();
            }
            if (Instant.now().getEpochSecond() >= expNum.longValue()) {
                return Optional.empty();
            }
            Object sub = payload.get("sub");
            if (sub == null || sub.toString().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(sub.toString());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private byte[] hmacSha256(String data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }
}
