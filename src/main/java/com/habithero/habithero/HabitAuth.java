package com.habithero.habithero;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
class HabitAuth {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration SESSION_DURATION = Duration.ofHours(24);
    private final HabitAccountRepository accounts;
    private final HabitSessionRepository sessions;

    HabitAuth(HabitAccountRepository accounts, HabitSessionRepository sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @Transactional
    public SessionView register(String username, String password) {
        username = normalizedUsername(username);
        if (!username.matches("[a-z0-9._-]{3,32}") || !validPassword(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        byte[] salt = randomBytes(16);
        String passwordHash = HexFormat.of().formatHex(salt) + ":" + HexFormat.of().formatHex(derive(password, salt));
        try {
            return issueSession(accounts.saveAndFlush(new HabitAccount(username, passwordHash)));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public SessionView login(String username, String password) {
        if (!validPassword(password)) throw unauthorized();
        HabitAccount account = accounts.findByUsername(normalizedUsername(username)).orElse(null);
        String[] parts = account == null ? null : account.passwordHash().split(":");
        byte[] salt = parts == null ? new byte[16] : HexFormat.of().parseHex(parts[0]);
        byte[] expected = parts == null ? new byte[32] : HexFormat.of().parseHex(parts[1]);
        if (!MessageDigest.isEqual(derive(password, salt), expected) || account == null) {
            throw unauthorized();
        }
        return issueSession(account);
    }

    Long ownerId(String authorization) {
        if (authorization == null) return null;
        return sessions.findByTokenHashAndExpiresAtAfter(tokenHash(authorization), Instant.now())
                .map(session -> session.account().id())
                .orElseThrow(HabitAuth::unauthorized);
    }

    @Transactional
    public void logout(String authorization) {
        if (authorization != null) sessions.deleteById(tokenHash(authorization));
    }

    private SessionView issueSession(HabitAccount account) {
        Instant now = Instant.now();
        sessions.removeExpired(now);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(32));
        sessions.save(new HabitSession(sha256(token), account, now.plus(SESSION_DURATION)));
        return new SessionView(account.username(), token);
    }

    private static String tokenHash(String authorization) {
        if (!authorization.startsWith("Bearer ") || authorization.length() != 50) throw unauthorized();
        return sha256(authorization.substring(7));
    }

    private static String normalizedUsername(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean validPassword(String password) {
        return password != null && password.length() >= 12 && password.length() <= 128;
    }

    private static byte[] randomBytes(int size) {
        byte[] array = new byte[size];
        RANDOM.nextBytes(array);
        return array;
    }

    private static byte[] derive(String password, byte[] salt) {
        var spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        } finally {
            spec.clearPassword();
        }
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    record SessionView(String username, String token) {
    }
}
