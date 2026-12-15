package de.geckosoft.geckoshoppinglistserver.validation;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidator;

import java.nio.charset.StandardCharsets;

public class BCryptPasswordValidator implements ConstraintValidator<ValidBCryptPassword, String> {

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        return password == null
                || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
