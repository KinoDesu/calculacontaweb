package dev.kinodesu.calculaconta.domain.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Divide um valor em partes sem perder centavos.
 *
 * <p>O valor é dividido em centavos inteiros; o resto (sempre menor que o número
 * de partes) é distribuído de 1 em 1 centavo para as primeiras partes. Assim a
 * soma das partes é sempre exatamente igual ao total.</p>
 */
public final class MoneySplitter {

    private MoneySplitter() {
    }

    public static List<BigDecimal> split(BigDecimal total, int parts) {
        if (total == null || total.signum() < 0) {
            throw new IllegalArgumentException("O valor a dividir deve ser maior ou igual a zero");
        }

        if (parts <= 0) {
            throw new IllegalArgumentException("A quantidade de partes deve ser maior que zero");
        }

        long cents = total.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
        long base = cents / parts;
        long remainder = cents % parts;

        List<BigDecimal> shares = new ArrayList<>(parts);

        for (int i = 0; i < parts; i++) {
            long shareCents = base + (i < remainder ? 1 : 0);
            shares.add(BigDecimal.valueOf(shareCents, 2));
        }

        return shares;
    }
}
