package example.dsg_be.domain.user.service;

import example.dsg_be.domain.user.exception.LoginLockedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);
    private static final String KEY_PREFIX = "login:fail:";

    private final StringRedisTemplate redisTemplate;

    public void checkLocked(String username) {
        String count = redisTemplate.opsForValue().get(key(username));
        if (count != null && Long.parseLong(count) >= MAX_FAILURES) {
            throw LoginLockedException.EXCEPTION;
        }
    }

    public void recordFailure(String username) {
        String key = key(username);
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && (count == 1 || count >= MAX_FAILURES)) {
            redisTemplate.expire(key, LOCK_DURATION);
        }
    }

    public void reset(String username) {
        redisTemplate.delete(key(username));
    }

    private String key(String username) {
        return KEY_PREFIX + username;
    }
}
