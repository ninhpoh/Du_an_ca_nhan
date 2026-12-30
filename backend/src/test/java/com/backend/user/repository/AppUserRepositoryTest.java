package com.backend.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.user.entity.AppUser;
import com.backend.user.entity.UserPreference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AppUserRepositoryTest {

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private UserPreferenceRepository userPreferenceRepository;

    @Test
    void shouldSaveAppUserAndUserPreference() {
        AppUser user = new AppUser();
        user.setFullName("Nguyen Van A");
        user.setEmail("nguyenvana@example.com");
        user.setPasswordHash("$2a$10$hashedpasswordvalue");
        user.setStatus("ACTIVE");

        AppUser savedUser = appUserRepository.saveAndFlush(user);

        UserPreference preference = new UserPreference();
        preference.setUser(savedUser);
        preference.setDefaultCurrency("VND");

        UserPreference savedPreference = userPreferenceRepository.saveAndFlush(preference);

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
        assertThat(savedPreference.getId()).isNotNull();
        assertThat(savedPreference.getDefaultCurrency()).isEqualTo("VND");
        assertThat(savedPreference.getUser().getId()).isEqualTo(savedUser.getId());
    }

    @Test
    void shouldCheckExistsByEmailAndFindByEmail() {
        AppUser user = new AppUser();
        user.setFullName("Tran Thi B");
        user.setEmail("tranthib@example.com");
        user.setPasswordHash("$2a$10$hashedpasswordvalue");
        user.setStatus("ACTIVE");
        appUserRepository.saveAndFlush(user);

        assertThat(appUserRepository.existsByEmail("tranthib@example.com")).isTrue();
        assertThat(appUserRepository.existsByEmail("other@example.com")).isFalse();
        assertThat(appUserRepository.findByEmail("tranthib@example.com"))
                .isPresent()
                .get()
                .extracting(AppUser::getFullName)
                .isEqualTo("Tran Thi B");
    }

    @Test
    void shouldEnforceUniqueEmailConstraint() {
        AppUser first = new AppUser();
        first.setFullName("User One");
        first.setEmail("dup@example.com");
        first.setPasswordHash("$2a$10$hashedpasswordvalue");
        first.setStatus("ACTIVE");
        appUserRepository.saveAndFlush(first);

        AppUser second = new AppUser();
        second.setFullName("User Two");
        second.setEmail("dup@example.com");
        second.setPasswordHash("$2a$10$hashedpasswordvalue");
        second.setStatus("ACTIVE");

        assertThatThrownBy(() -> appUserRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
