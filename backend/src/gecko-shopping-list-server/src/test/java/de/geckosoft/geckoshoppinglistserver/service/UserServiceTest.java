package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.User;
import de.geckosoft.geckoshoppinglistserver.exception.EmailAlreadyRegisteredException;
import de.geckosoft.geckoshoppinglistserver.exception.InvalidCredentialsException;
import de.geckosoft.geckoshoppinglistserver.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registerSavesUserWithNormalizedEmailAndEncodedPassword() {
        when(userRepository.existsByEmailIgnoreCase("mike@testi.org"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword123");

        userService.register("Mike", "MIKE@TeStI.OrG ", "password123");
        ArgumentCaptor<User> userArgumentCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userArgumentCaptor.capture());
        User savedUser = userArgumentCaptor.getValue();
        assertEquals("mike@testi.org", savedUser.getEmail());
        assertEquals("encodedPassword123", savedUser.getPasswordHash());
        verify(passwordEncoder).encode("password123");
    }

    @Test
    void registerThrowsExceptionWhenEmailAlreadyExists() {
        when(userRepository.existsByEmailIgnoreCase("mike@testi.org"))
                .thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class, () -> {
            userService.register("Mike", "MIKE@TeStI.OrG ", "password123");
        });

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void testLoginWithValidCredentials() {
        User user = new User();
        user.setEmail("mike@testi.org");
        user.setPasswordHash("encodedPassword123");

        when(userRepository.findByEmailIgnoreCase("mike@testi.org"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encodedPassword123"))
                .thenReturn(true);

        User loggedInUser = userService.login("mike@testi.org ", "password123");
        assertEquals(user, loggedInUser);
    }

    @Test
    void testLoginWithInvalidCredentials() {
        User user = new User();
        user.setEmail("mike@testi.org");
        user.setPasswordHash("encodedPassword123");

        when(userRepository.findByEmailIgnoreCase("mike@testi.org"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "encodedPassword123"))
                .thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> {
            userService.login("mike@testi.org ", "wrongPassword");
        });
    }

    @Test
    void testLoginWithNonExistentEmail() {
        when(userRepository.findByEmailIgnoreCase("mike@testi.org"))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> {
            userService.login("mike@testi.org ", "password123");
        });
    }
}