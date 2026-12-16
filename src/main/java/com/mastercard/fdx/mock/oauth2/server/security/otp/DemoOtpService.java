package com.mastercard.fdx.mock.oauth2.server.security.otp;

import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
@Profile("local")
public class DemoOtpService {

    public static final String USERNAME = "fdxotpuser";
    private static final String KEY = DemoOtpService.class.getName();
    private final Clock clock;
    private final SecureRandom random;

    public DemoOtpService() {
        this(Clock.systemUTC(), new SecureRandom());
    }

    DemoOtpService(Clock clock, SecureRandom random) {
        this.clock = clock;
        this.random = random;
    }

    public void start(HttpSession session) {
        synchronized (session) {
            session.setAttribute(KEY, challenge(null, 5));
        }
    }

    public Snapshot status(HttpSession session) {
        if (session == null) {
            return null;
        }
        synchronized (session) {
            Challenge challenge = (Challenge) session.getAttribute(KEY);
            return challenge == null ? null : snapshot(challenge);
        }
    }

    public Snapshot resend(HttpSession session) {
        if (session == null) {
            throw new ChallengeException("restart", "Please sign in again.");
        }
        synchronized (session) {
            Challenge current = (Challenge) session.getAttribute(KEY);
            if (current == null) {
                throw new ChallengeException("restart", "Please sign in again.");
            }
            if (clock.instant().isBefore(current.resendAt())) {
                throw new ChallengeException("cooldown", "Wait 30 seconds before requesting another code.");
            }
            Challenge replacement = challenge(current.code(), current.attemptsRemaining());
            session.setAttribute(KEY, replacement);
            return snapshot(replacement);
        }
    }

    public void verify(HttpSession session, String code) {
        if (session == null) {
            throw new ChallengeException("restart", "Please sign in again.");
        }
        synchronized (session) {
            Challenge current = (Challenge) session.getAttribute(KEY);
            if (current == null) {
                throw new ChallengeException("restart", "Please sign in again.");
            }
            if (!clock.instant().isBefore(current.expiresAt())) {
                throw new ChallengeException("expired", "Code expired. Request a new code.");
            }
            if (code == null || !code.matches("[0-9]{6}") || !current.code().equals(code)) {
                int remaining = current.attemptsRemaining() - 1;
                if (remaining == 0) {
                    session.removeAttribute(KEY);
                    throw new ChallengeException("restart", "Too many incorrect codes. Please sign in again.");
                }
                session.setAttribute(KEY, new Challenge(current.code(), current.expiresAt(),
                        current.resendAt(), remaining));
                throw new ChallengeException("incorrect", "Incorrect code. Please try again.");
            }
            session.removeAttribute(KEY);
        }
    }

    public void clear(HttpSession session) {
        if (session != null) {
            synchronized (session) {
                session.removeAttribute(KEY);
            }
        }
    }

    private Challenge challenge(String previousCode, int attempts) {
        String code;
        do {
            code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        } while (code.equals(previousCode));
        Instant now = clock.instant();
        return new Challenge(code, now.plusSeconds(120), now.plusSeconds(30), attempts);
    }

    private Snapshot snapshot(Challenge challenge) {
        return new Snapshot(challenge.code(), challenge.expiresAt(), challenge.resendAt(),
                challenge.attemptsRemaining(), clock.instant());
    }

    private record Challenge(String code, Instant expiresAt, Instant resendAt,
                             int attemptsRemaining) implements Serializable { }

    // The `code` is intentionally exposed to the browser so the local demo can show it
    // on screen (this is a UI simulation, not real 2FA; see README). Only ever returned
    // under @Profile("local"). If this type is reused in a non-demo/server-side context,
    // introduce a separate view DTO (or @JsonIgnore the code) so it is not leaked.
    public record Snapshot(String code, Instant expiresAt, Instant resendAt,
                           int attemptsRemaining, Instant serverTime) { }

    public static class ChallengeException extends RuntimeException {
        private final String code;

        public ChallengeException(String code, String message) {
            super(message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }
}
