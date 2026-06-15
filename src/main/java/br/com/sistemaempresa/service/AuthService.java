package br.com.sistemaempresa.service;

import br.com.sistemaempresa.model.Funcionario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class AuthService {
    private static final String PASSWORD_PREFIX = "PBKDF2";
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_KEY_LENGTH = 256;
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DatabaseService database;

    public AuthService(DatabaseService database) {
        this.database = database;
    }

    public Optional<Funcionario> login(String usuario, String senha) {
        if (usuario == null || senha == null) {
            return Optional.empty();
        }
        String normalizedUser = normalizeUser(usuario);
        Optional<Funcionario> found = database.funcionarios().stream()
                .filter(Funcionario::isAtivo)
                .filter(funcionario -> normalizedUser.equals(normalizeUser(funcionario.getUsuario())))
                .findFirst();
        if (found.isEmpty() || !verifyPassword(senha, found.get().getSenhaHash())) {
            return Optional.empty();
        }
        if (isLegacyHash(found.get().getSenhaHash())) {
            found.get().setSenhaHash(hashPassword(senha));
            database.save();
        }
        return found;
    }

    public String hashPassword(String senha) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(senha, salt, PBKDF2_ITERATIONS);
        return PASSWORD_PREFIX + "$" + PBKDF2_ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    public String normalizeUser(String usuario) {
        return DomainValidator.normalizeUser(usuario);
    }

    private boolean verifyPassword(String senha, String storedHash) {
        if (storedHash == null || storedHash.isBlank()) {
            return false;
        }
        if (storedHash.startsWith(PASSWORD_PREFIX + "$")) {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4) {
                return false;
            }
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = pbkdf2(senha, salt, iterations);
                return MessageDigest.isEqual(expected, actual);
            } catch (IllegalArgumentException exception) {
                return false;
            }
        }
        if (isLegacyHash(storedHash)) {
            return MessageDigest.isEqual(storedHash.getBytes(StandardCharsets.UTF_8),
                    legacySha256(senha).getBytes(StandardCharsets.UTF_8));
        }
        return false;
    }

    private byte[] pbkdf2(String senha, byte[] salt, int iterations) {
        try {
            KeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, iterations, PBKDF2_KEY_LENGTH);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new IllegalStateException("PBKDF2 nao disponivel", exception);
        }
    }

    private String legacySha256(String senha) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(senha.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 nao disponivel", exception);
        }
    }

    private boolean isLegacyHash(String storedHash) {
        return storedHash != null && storedHash.matches("[0-9a-fA-F]{64}");
    }
}
