package com.meganar.hrms.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates the one-time password handed to a newly provisioned account.
 *
 * The value is emailed to the person and hashed with BCrypt before storage — it is never
 * written to the database in the clear, never logged, and never returned by an API.
 *
 * Uses {@link SecureRandom} (not {@code java.util.Random}) so the output cannot be
 * predicted from previously issued passwords.
 */
@Component
public class TemporaryPasswordGenerator {

    /** Comfortably above the 12-character minimum without being painful to retype. */
    private static final int LENGTH = 14;

    /*
     * Look-alike characters (0/O, 1/l/I) are left out on purpose: the password is read out
     * of an email and typed by hand, and a mistyped credential looks like a broken system.
     */
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SPECIALS = "!@#$%&*?-_+";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIALS;

    private final SecureRandom random = new SecureRandom();

    /**
     * @return a random password containing at least one uppercase letter, one lowercase
     *         letter, one digit and one special character.
     */
    public String generate() {
        List<Character> characters = new ArrayList<>(LENGTH);

        // Guarantee one of each required class first, so the result always satisfies the
        // policy instead of relying on chance.
        characters.add(pick(UPPER));
        characters.add(pick(LOWER));
        characters.add(pick(DIGITS));
        characters.add(pick(SPECIALS));

        while (characters.size() < LENGTH) {
            characters.add(pick(ALL));
        }

        // Fisher-Yates shuffle, so the guaranteed characters aren't always in positions 0-3.
        for (int i = characters.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char tmp = characters.get(i);
            characters.set(i, characters.get(j));
            characters.set(j, tmp);
        }

        StringBuilder sb = new StringBuilder(LENGTH);
        characters.forEach(sb::append);
        return sb.toString();
    }

    private char pick(String pool) {
        return pool.charAt(random.nextInt(pool.length()));
    }
}
