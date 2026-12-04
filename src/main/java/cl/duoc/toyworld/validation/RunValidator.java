package cl.duoc.toyworld.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;

/** Misma regla que validarRun() del frontend (módulo 11). Null/vacío lo resuelve @NotBlank. */
public class RunValidator implements ConstraintValidator<Run, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext ctx) {
        return valor == null || valor.isBlank() || esValido(valor);
    }

    /** "12.345.678-k" -> "12345678-K". */
    public static String normalizar(String run) {
        return run == null ? null : run.replace(".", "").trim().toUpperCase(Locale.ROOT);
    }

    public static boolean esValido(String run) {
        String limpio = normalizar(run);
        if (limpio == null || !limpio.matches("^\\d{7,8}-[\\dK]$")) return false;
        String[] partes = limpio.split("-");
        String cuerpo = partes[0];
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplo;
            multiplo = multiplo == 7 ? 2 : multiplo + 1;
        }
        int resto = 11 - (suma % 11);
        String esperado = resto == 11 ? "0" : resto == 10 ? "K" : String.valueOf(resto);
        return esperado.equals(partes[1]);
    }
}
