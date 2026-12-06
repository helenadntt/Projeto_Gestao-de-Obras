package br.com.gestaoobras.api.service.chat.tools;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Formatos {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formatos() {
    }

    static String moeda(BigDecimal valor) {
        return valor == null ? "-" : NumberFormat.getCurrencyInstance(PT_BR).format(valor);
    }

    static String data(LocalDate data) {
        return data == null ? "-" : data.format(DATA);
    }
}
