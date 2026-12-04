package com.tasktioner.task.user;

import com.tasktioner.task.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the signed-in user's profile and saves their preferences. */
@Service
public class ProfileService {

    private final UserRepository userRepository;

    /**
     * Created by Spring (constructor injection).
     *
     * @param userRepository access to the {@code users} table
     */
    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Reads the signed-in user's profile.
     *
     * @param userId id of the signed-in user (from the token)
     * @return the user's profile
     * @throws NotFoundException if the account was deleted after the token was issued
     */
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        return ProfileResponse.from(findUser(userId));
    }

    /**
     * Saves avatar, theme and font size. No explicit {@code save()} call is needed: inside a transaction
     * Hibernate notices the changed fields of a loaded entity and writes them when the transaction commits.
     *
     * @param userId  id of the signed-in user
     * @param request the new preferences (already validated)
     * @return the updated profile
     * @throws NotFoundException if the account no longer exists
     */
    @Transactional
    public ProfileResponse updatePreferences(Long userId, PreferencesRequest request) {
        User user = findUser(userId);
        user.setAvatar(request.avatar());
        user.setTheme(request.theme());
        user.setFontSize(request.fontSize());
        return ProfileResponse.from(user);
    }

    /**
     * Loads a user entity; also used by the category and task services to set the owner of new rows.
     *
     * @param userId id of the user
     * @return the entity
     * @throws NotFoundException if there is no such user
     */
    public User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Your account no longer exists. Please sign in again."));
    }
}
