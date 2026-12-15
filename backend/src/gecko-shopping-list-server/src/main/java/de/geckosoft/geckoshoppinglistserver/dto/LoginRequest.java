package de.geckosoft.geckoshoppinglistserver.dto;

import de.geckosoft.geckoshoppinglistserver.validation.ValidBCryptPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank
    @Email
    String email,
    @NotBlank
    @ValidBCryptPassword
    String password
) {}
