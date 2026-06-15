package br.com.sistemaempresa.service;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class DomainValidator {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern USER = Pattern.compile("^[a-z0-9._-]{3,40}$");

    private DomainValidator() {
    }

    public static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isBlank()) {
            throw new IllegalArgumentException(fieldName + " e obrigatorio.");
        }
        return value.trim();
    }

    public static String normalizeUser(String usuario) {
        return usuario == null ? "" : usuario.trim().toLowerCase();
    }

    public static String requireValidUser(String usuario) {
        String normalized = normalizeUser(usuario);
        if (!USER.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Usuario deve ter de 3 a 40 caracteres e usar apenas letras, numeros, ponto, hifen ou underline.");
        }
        return normalized;
    }

    public static String requireValidEmail(String email) {
        String clean = requireText(email, "E-mail");
        if (!EMAIL.matcher(clean).matches()) {
            throw new IllegalArgumentException("E-mail invalido.");
        }
        return clean;
    }

    public static void requireStrongPassword(String senha) {
        if (senha == null || senha.length() < 8) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres.");
        }
        boolean hasLetter = senha.chars().anyMatch(Character::isLetter);
        boolean hasDigit = senha.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException("A senha deve conter letras e numeros.");
        }
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String fieldName) {
        BigDecimal safeValue = value == null ? BigDecimal.ZERO : value;
        if (safeValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " nao pode ser negativo.");
        }
        return safeValue;
    }
}
