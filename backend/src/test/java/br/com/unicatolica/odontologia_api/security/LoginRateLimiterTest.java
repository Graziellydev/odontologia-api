package br.com.unicatolica.odontologia_api.security;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

class LoginRateLimiterTest {
    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
    private static String failure() { throw new BadCredentialsException("invalid"); }

    @Test void limitaExpiraIsolaELimpaNoSucesso() {
        var clock = new MutableClock();
        var limiter = new LoginRateLimiter(2, 60, clock);
        assertThrows(BadCredentialsException.class, () -> limiter.autenticar("a", " Email ", LoginRateLimiterTest::failure));
        assertEquals("ok", limiter.autenticar("a", "email", () -> "ok"));
        assertThrows(BadCredentialsException.class, () -> limiter.autenticar("a", "email", LoginRateLimiterTest::failure));
        assertThrows(BadCredentialsException.class, () -> limiter.autenticar("a", "email", LoginRateLimiterTest::failure));
        assertThrows(LoginRateLimiter.LimitExceededException.class, () -> limiter.autenticar("a", "email", () -> "ok"));
        assertEquals("ok", limiter.autenticar("b", "email", () -> "ok"));
        assertEquals("ok", limiter.autenticar("a", "outro", () -> "ok"));
        clock.now = clock.now.plusSeconds(60);
        assertEquals("ok", limiter.autenticar("a", "email", () -> "ok"));
    }

    @Test void concorrenciaNaoUltrapassaLimite() throws Exception {
        var limiter = new LoginRateLimiter(3, 60, Clock.systemUTC());
        var calls = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(12)) {
            for (int i = 0; i < 30; i++) executor.submit(() -> {
                try { limiter.autenticar("ip", "id", () -> { calls.incrementAndGet(); return failure(); }); }
                catch (BadCredentialsException | LoginRateLimiter.LimitExceededException expected) { }
            });
            executor.shutdown();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
        assertEquals(3, calls.get());
    }
}
