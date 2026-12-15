package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.User;
import de.geckosoft.geckoshoppinglistserver.exception.EmailAlreadyRegisteredException;
import de.geckosoft.geckoshoppinglistserver.exception.InvalidCredentialsException;
import de.geckosoft.geckoshoppinglistserver.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public void register(String displayName, String email, String password) {
        email = email.trim().toLowerCase(Locale.ROOT); // Normalize email to lowercase

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException("Email already exists");
        }

        User user = new User();
        user.setDisplayName(displayName.trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));

        userRepository.save(user);
    }

    public User login(String email, String password) {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        return user;
    }
}
