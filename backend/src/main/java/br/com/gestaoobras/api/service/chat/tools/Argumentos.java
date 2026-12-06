package br.com.gestaoobras.api.service.chat.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Leitura tipada e defensiva dos argumentos enviados pelo modelo. */
public final class Argumentos {

    private final ObjectNode node;

    public Argumentos(ObjectNode node) {
        this.node = node;
    }

    public ObjectNode raw() {
        return node;
    }

    public String texto(String campo, int max) {
        JsonNode v = node.get(campo);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText().trim();
        if (s.isEmpty()) {
            return null;
        }
        if (s.length() > max) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' excede " + max + " caracteres.");
        }
        return s;
    }

    public String textoObrigatorio(String campo, int max) {
        String s = texto(campo, max);
        if (s == null) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' é obrigatório.");
        }
        return s;
    }

    public Long id(String campo) {
        JsonNode v = node.get(campo);
        if (v == null || v.isNull() || v.asText().isBlank()) {
            return null;
        }
        if (v.isNumber() && v.canConvertToLong() && v.asLong() > 0) {
            return v.asLong();
        }
        try {
            long l = Long.parseLong(v.asText().trim());
            if (l > 0) {
                return l;
            }
        } catch (NumberFormatException ignored) {
            // cai na mensagem abaixo
        }
        throw new FerramentaInvalidaException("O campo '" + campo + "' deve ser um identificador numérico positivo.");
    }

    public Integer inteiro(String campo, int min, int max) {
        JsonNode v = node.get(campo);
        if (v == null || v.isNull()) {
            return null;
        }
        int i;
        try {
            i = v.isNumber() ? v.asInt() : Integer.parseInt(v.asText().trim().replace("%", ""));
        } catch (NumberFormatException ex) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' deve ser um número inteiro.");
        }
        if (i < min || i > max) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' deve estar entre " + min + " e " + max + ".");
        }
        return i;
    }

    public BigDecimal decimal(String campo) {
        JsonNode v = node.get(campo);
        if (v == null || v.isNull()) {
            return null;
        }
        try {
            return v.isNumber() ? v.decimalValue() : new BigDecimal(v.asText().trim());
        } catch (NumberFormatException ex) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' deve ser numérico (ex.: 1850.00).");
        }
    }

    public LocalDate data(String campo) {
        String s = texto(campo, 10);
        if (s == null) {
            return null;
        }
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException ex) {
            throw new FerramentaInvalidaException("O campo '" + campo + "' deve estar no formato AAAA-MM-DD.");
        }
    }

    public <E extends Enum<E>> E enumeracao(String campo, Class<E> tipo) {
        String s = texto(campo, 40);
        if (s == null) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, s.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new FerramentaInvalidaException("Valor inválido para '" + campo + "': " + s + ".");
        }
    }
}
