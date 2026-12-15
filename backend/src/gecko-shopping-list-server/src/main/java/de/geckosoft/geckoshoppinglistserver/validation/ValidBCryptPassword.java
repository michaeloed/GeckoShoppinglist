package de.geckosoft.geckoshoppinglistserver.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = BCryptPasswordValidator.class)
public @interface ValidBCryptPassword {

    String message() default "Invalid BCrypt password";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
