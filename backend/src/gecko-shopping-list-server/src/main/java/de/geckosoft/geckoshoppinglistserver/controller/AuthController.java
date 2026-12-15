package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.dto.LoginRequest;
import de.geckosoft.geckoshoppinglistserver.dto.LoginResponse;
import de.geckosoft.geckoshoppinglistserver.dto.RegisterRequest;
import de.geckosoft.geckoshoppinglistserver.entity.User;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtService jwtService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest registerRequest) {
        userService.register(
                registerRequest.getDisplayName(),
                registerRequest.getEmail(),
                registerRequest.getPassword());
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest loginRequest) {
        User user = userService.login(loginRequest.email(), loginRequest.password());
        return new LoginResponse(jwtService.createToken(user.getId()));
    }
}
