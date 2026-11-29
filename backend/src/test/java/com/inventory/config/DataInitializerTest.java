package com.inventory.config;

import com.inventory.model.Role;
import com.inventory.model.User;
import com.inventory.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DataInitializerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Test
    void defaultAdminMustChangePasswordOnFirstLogin() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        new DataInitializer(userRepository, passwordEncoder, " ADMIN@Test.com ", "Admin123!", true).run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        User admin = saved.getValue();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.getEmail()).isEqualTo("admin@test.com");
        assertThat(admin.isMustChangePassword()).isTrue();
        // İlk şifrenin süresi dolmaz; sadece değiştirilmesi zorunludur
        assertThat(admin.getTemporaryPasswordExpiresAt()).isNull();
        assertThat(passwordEncoder.matches("Admin123!", admin.getPassword())).isTrue();
    }

    @Test
    void forcedChangeCanBeDisabled() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        new DataInitializer(userRepository, passwordEncoder, "admin@test.com", "Admin123!", false).run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().isMustChangePassword()).isFalse();
    }

    @Test
    void doesNothingWhenAnAdminAlreadyExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        new DataInitializer(userRepository, passwordEncoder, "admin@test.com", "Admin123!", true).run(null);

        verify(userRepository, never()).save(any());
    }
}
