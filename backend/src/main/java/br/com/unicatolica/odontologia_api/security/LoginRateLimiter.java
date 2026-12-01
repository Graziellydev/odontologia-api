package br.com.unicatolica.odontologia_api.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final Object[] locks = new Object[256];
    private final int limit;
    private final long windowMillis;
    private final Clock clock;

    @Autowired
    public LoginRateLimiter(@Value("${app.auth.login.rate-limit.max-failures:5}") int limit,
                            @Value("${app.auth.login.rate-limit.window-seconds:900}") long windowSeconds) {
        this(limit, windowSeconds, Clock.systemUTC());
    }

    public LoginRateLimiter(int limit, long windowSeconds, Clock clock) {
        this.limit = Math.max(1, limit);
        this.windowMillis = Math.max(1, windowSeconds) * 1000;
        this.clock = clock;
        java.util.Arrays.setAll(locks, ignored -> new Object());
    }

    public <T> T autenticar(String ip, String identificador, Supplier<T> action) {
        String key = hash((ip == null ? "" : ip) + "\u0000" +
                (identificador == null ? "" : identificador.trim().toLowerCase(Locale.ROOT)));
        synchronized (locks[(key.hashCode() & Integer.MAX_VALUE) % locks.length]) {
            long now = clock.millis();
            Bucket bucket = buckets.get(key);
            if (bucket != null && now - bucket.start >= windowMillis) {
                buckets.remove(key, bucket);
                bucket = null;
            }
            if (bucket != null && bucket.failures >= limit) throw new LimitExceededException();
            try {
                T result = action.get();
                buckets.remove(key);
                return result;
            } catch (BadCredentialsException ex) {
                if (bucket == null) {
                    bucket = new Bucket(now);
                    buckets.put(key, bucket);
                }
                bucket.failures++;
                if (buckets.size() > 20000) buckets.entrySet().removeIf(e -> now - e.getValue().start >= windowMillis);
                throw ex;
            }
        }
    }

    private static String hash(String input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }

    private static final class Bucket {
        final long start;
        int failures;
        Bucket(long start) { this.start = start; }
    }

    public static final class LimitExceededException extends RuntimeException { }
}
