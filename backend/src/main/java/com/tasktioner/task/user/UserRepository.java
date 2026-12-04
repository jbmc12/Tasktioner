package com.tasktioner.task.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Database access for {@link User}. Spring Data writes the implementation: the SQL of each method is derived
 * from its name (for example {@code existsByEmail} becomes {@code SELECT ... WHERE email = ?}).
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds an account by username (used to sign in).
     *
     * @param username the username to look up
     * @return the user, or empty if no account has that username
     */
    Optional<User> findByUsername(String username);

    /**
     * Checks whether a username is taken (used when registering).
     *
     * @param username the username to check
     * @return {@code true} if an account already uses it
     */
    boolean existsByUsername(String username);

    /**
     * Checks whether an email is taken (used when registering).
     *
     * @param email the email to check
     * @return {@code true} if an account already uses it
     */
    boolean existsByEmail(String email);
}
