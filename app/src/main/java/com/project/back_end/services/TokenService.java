package com.project.back_end.services;

import com.project.back_end.models.Admin;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Locale;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TokenService {

    private static final long SEVEN_DAYS_MILLIS = 7L * 24 * 60 * 60 * 1000;

    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    @Value("${jwt.secret:defaultSecretKeyForSmartClinicJwtTokenGeneration123456}")
    private String jwtSecret;

    public TokenService(
            AdminRepository adminRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository) {
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    public SecretKey getSigningKey() {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(jwtSecret);
            if (keyBytes.length < 32) {
                keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(String identifier) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + SEVEN_DAYS_MILLIS);

        return Jwts.builder()
                .subject(identifier)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    public String generateToken(String identifier, String role) {
        return generateToken(identifier);
    }

    public String extractIdentifier(String token) {
        String cleaned = cleanToken(token);
        if (cleaned == null) {
            return null;
        }
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(cleaned)
                .getPayload();
        return claims.getSubject();
    }

    public String extractEmail(String token) {
        return extractIdentifier(token);
    }

    public Long extractDoctorId(String token) {
        String identifier = extractIdentifier(token);
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        Doctor doctor = doctorRepository.findByEmail(identifier);
        return doctor != null ? doctor.getId() : null;
    }

    public boolean validateToken(String token, String user) {
        try {
            if (token == null || token.isBlank() || user == null || user.isBlank()) {
                return false;
            }
            String identifier = extractIdentifier(token);
            if (identifier == null || identifier.isBlank()) {
                return false;
            }

            return switch (user.trim().toLowerCase(Locale.ROOT)) {
                case "admin" -> {
                    Admin admin = adminRepository.findByUsername(identifier);
                    yield admin != null;
                }
                case "doctor" -> {
                    Doctor doctor = doctorRepository.findByEmail(identifier);
                    yield doctor != null;
                }
                case "patient" -> {
                    Patient patient = patientRepository.findByEmail(identifier);
                    yield patient != null;
                }
                default -> false;
            };
        } catch (Exception e) {
            return false;
        }
    }

    private String cleanToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String trimmed = token.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return trimmed.substring(7).trim();
        }
        return trimmed;
    }
}
