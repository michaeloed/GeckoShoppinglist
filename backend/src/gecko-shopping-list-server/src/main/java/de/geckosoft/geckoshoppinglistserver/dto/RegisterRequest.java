package de.geckosoft.geckoshoppinglistserver.dto;

import de.geckosoft.geckoshoppinglistserver.validation.ValidBCryptPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank
    @Size(max = 100)
    private String displayName;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotBlank
    @ValidBCryptPassword
    private String password;
}
