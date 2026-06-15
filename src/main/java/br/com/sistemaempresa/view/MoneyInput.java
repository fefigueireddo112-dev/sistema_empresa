package br.com.sistemaempresa.view;

import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.util.Optional;

final class MoneyInput {
    private MoneyInput() {
    }

    static TextField field(BigDecimal value) {
        TextField field = new TextField();
        field.setPromptText("R$ 0,00");
        if (value != null && value.compareTo(BigDecimal.ZERO) > 0) {
            field.setText(format(value));
        } else {
            field.setText("R$ ");
        }
        final boolean[] updating = {false};
        field.textProperty().addListener((obs, oldValue, newValue) -> {
            if (updating[0]) {
                return;
            }
            String formatted = format(newValue);
            if (!formatted.equals(newValue)) {
                updating[0] = true;
                field.setText(formatted);
                field.positionCaret(field.getText().length());
                updating[0] = false;
            }
        });
        field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused && isBlank(field.getText())) {
                field.setText("R$ ");
                field.positionCaret(field.getText().length());
            }
        });
        return field;
    }

    static BigDecimal parse(String text) {
        String normalized = normalize(text);
        if (normalized.isBlank()) {
            throw new NumberFormatException("Valor vazio");
        }
        return new BigDecimal(normalized);
    }

    static BigDecimal optionalValue(String text) {
        if (normalize(text).isBlank()) {
            return BigDecimal.ZERO;
        }
        return parse(text);
    }

    static Optional<BigDecimal> optional(String text) {
        if (normalize(text).isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(parse(text));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Valor invalido: " + text);
        }
    }

    private static String format(BigDecimal value) {
        return format(value == null ? "" : value.movePointRight(2).toPlainString());
    }

    private static String format(String text) {
        String digits = text == null ? "" : text.replaceAll("\\D", "");
        if (digits.isBlank()) {
            return "R$ ";
        }
        while (digits.length() > 1 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (digits.length() == 1) {
            digits = "00" + digits;
        } else if (digits.length() == 2) {
            digits = "0" + digits;
        }

        String cents = digits.substring(digits.length() - 2);
        String reais = digits.substring(0, digits.length() - 2);
        StringBuilder grouped = new StringBuilder();
        for (int index = 0; index < reais.length(); index++) {
            if (index > 0 && (reais.length() - index) % 3 == 0) {
                grouped.append('.');
            }
            grouped.append(reais.charAt(index));
        }
        return "R$ " + grouped + "," + cents;
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String digits = text.replaceAll("\\D", "");
        if (digits.isBlank()) {
            return "";
        }
        while (digits.length() > 1 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (digits.length() == 1) {
            digits = "00" + digits;
        } else if (digits.length() == 2) {
            digits = "0" + digits;
        }
        String cents = digits.substring(digits.length() - 2);
        String reais = digits.substring(0, digits.length() - 2);
        return reais + "." + cents;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isBlank();
    }
}
