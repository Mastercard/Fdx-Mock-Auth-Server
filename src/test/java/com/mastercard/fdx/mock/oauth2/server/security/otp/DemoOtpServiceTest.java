package com.mastercard.fdx.mock.oauth2.server.security.otp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DemoOtpServiceTest {
    private final Instant start = Instant.parse("2026-10-27T12:00:00Z");
    private final Clock clock = mock(Clock.class);
    private final SecureRandom random = mock(SecureRandom.class);
    private final MockHttpSession session = new MockHttpSession();
    private DemoOtpService otp;

    @BeforeEach
    void setup() {
        when(clock.instant()).thenReturn(start);
        when(random.nextInt(1_000_000)).thenReturn(12, 34, 56);
        otp = new DemoOtpService(clock, random);
        otp.start(session);
    }

    @Test
    void generatesSixDigitsWithLeadingZeroesAndServerLimits() {
        var state = otp.status(session);
        assertEquals("000012", state.code());
        assertEquals(start.plusSeconds(120), state.expiresAt());
        assertEquals(start.plusSeconds(30), state.resendAt());
        assertEquals(5, state.attemptsRemaining());
        assertEquals(start, state.serverTime());
    }

    @Test
    void acceptsOnlyOnce() {
        otp.verify(session, "000012");
        assertNull(otp.status(session));
        assertEquals("restart", assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.verify(session, "000012")).code());
    }

    @Test
    void acceptsImmediatelyBeforeExpiryButNotAtExpiry() {
        when(clock.instant()).thenReturn(start.plusSeconds(119));
        otp.verify(session, "000012");
        otp.start(session);
        when(clock.instant()).thenReturn(start.plusSeconds(239));
        assertEquals("expired", assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.verify(session, "000034")).code());
    }

    @Test
    void fiveWrongAttemptsRequirePasswordAgain() {
        for (int attempt = 0; attempt < 4; attempt++) {
            assertEquals("incorrect", assertThrows(DemoOtpService.ChallengeException.class,
                    () -> otp.verify(session, "wrong")).code());
        }
        assertEquals(1, otp.status(session).attemptsRemaining());
        assertEquals("restart", assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.verify(session, "000000")).code());
        assertNull(otp.status(session));
    }

    @Test
    void resendEnforcesBoundaryReplacesCodeAndKeepsAttemptBudget() {
        assertThrows(DemoOtpService.ChallengeException.class, () -> otp.verify(session, null));
        when(clock.instant()).thenReturn(start.plusSeconds(29));
        assertEquals("cooldown", assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.resend(session)).code());
        when(clock.instant()).thenReturn(start.plusSeconds(30));
        var replacement = otp.resend(session);
        assertEquals("000034", replacement.code());
        assertEquals(4, replacement.attemptsRemaining());
        assertEquals(start.plusSeconds(150), replacement.expiresAt());
        assertEquals("incorrect", assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.verify(session, "000012")).code());
        otp.verify(session, "000034");
    }

    @Test
    void resendNeverReissuesThePreviousCode() {
        when(random.nextInt(1_000_000)).thenReturn(12, 12, 99);
        when(clock.instant()).thenReturn(start.plusSeconds(30));
        assertEquals("000099", otp.resend(session).code());
    }

    @Test
    void expiredChallengeCanBeReplaced() {
        when(clock.instant()).thenReturn(start.plusSeconds(121));
        assertEquals("000034", otp.resend(session).code());
    }

    @Test
    void challengeIsSessionBoundAndCancellationClearsIt() {
        assertNull(otp.status(new MockHttpSession()));
        assertNull(otp.status(null));
        assertThrows(DemoOtpService.ChallengeException.class,
                () -> otp.verify(new MockHttpSession(), "000012"));
        assertThrows(DemoOtpService.ChallengeException.class, () -> otp.resend(null));
        otp.clear(session);
        assertThrows(DemoOtpService.ChallengeException.class, () -> otp.verify(session, "000012"));
        otp.clear(null);
    }

    @Test
    void freshLoginReplacesChallengeAndResetsAttemptBudget() {
        assertThrows(DemoOtpService.ChallengeException.class, () -> otp.verify(session, "wrong"));
        otp.start(session);
        assertEquals("000034", otp.status(session).code());
        assertEquals(5, otp.status(session).attemptsRemaining());
    }

    @Test
    void concurrentVerificationCanSucceedOnlyOnce() throws Exception {
        var realOtp = new DemoOtpService(Clock.fixed(start, ZoneOffset.UTC), new SecureRandom());
        realOtp.start(session);
        String code = realOtp.status(session).code();
        var gate = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<Boolean> verify = () -> {
                assertTrue(gate.await(5, TimeUnit.SECONDS));
                try {
                    realOtp.verify(session, code);
                    return true;
                } catch (DemoOtpService.ChallengeException ex) {
                    return false;
                }
            };
            var first = executor.submit(verify);
            var second = executor.submit(verify);
            gate.countDown();
            assertNotEquals(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }
}
