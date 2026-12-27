package com.meganar.hrms.service;

import com.meganar.hrms.entity.User;
import com.meganar.hrms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * AVAILABILITY / CONFIDENTIALITY control: throttles credential-stuffing and brute-force
 * attempts by locking an account for a period after repeated failures.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;

    public LoginAttemptService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Minutes remaining on an active lockout, or 0 when the account is not locked. */
    @Transactional(readOnly = true)
    public long lockedMinutesRemaining(String email) {
        return userRepository.findByEmail(email)
                .map(u -> {
                    LocalDateTime until = u.getLockoutUntil();
                    if (until == null || until.isBefore(LocalDateTime.now())) return 0L;
                    long mins = Duration.between(LocalDateTime.now(), until).toMinutes();
                    return Math.max(mins, 1L);
                })
                .orElse(0L);
    }

    /**
     * Records a failed attempt and locks the account once the threshold is reached.
     * REQUIRES_NEW so the counter survives even when the surrounding request fails.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String email) {
        userRepository.findByEmail(email).ifPresent(u -> {
            int attempts = u.getFailedLoginAttempts() + 1;
            u.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_ATTEMPTS) {
                u.setLockoutUntil(LocalDateTime.now().plus(LOCKOUT_DURATION));
                u.setFailedLoginAttempts(0);
            }
            userRepository.save(u);
        });
    }

    /** Clears the counter after a successful sign-in. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(String email) {
        userRepository.findByEmail(email).ifPresent(u -> {
            if (u.getFailedLoginAttempts() != 0 || u.getLockoutUntil() != null) {
                u.setFailedLoginAttempts(0);
                u.setLockoutUntil(null);
                userRepository.save(u);
            }
        });
    }
}
