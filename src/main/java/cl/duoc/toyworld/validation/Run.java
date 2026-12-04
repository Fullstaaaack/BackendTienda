package cl.duoc.toyworld.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Valida un RUN chileno con dígito verificador (formato 12345678-5 o 12.345.678-K). */
@Documented
@Constraint(validatedBy = RunValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Run {
    String message() default "RUN inválido (ej: 12345678-5)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
