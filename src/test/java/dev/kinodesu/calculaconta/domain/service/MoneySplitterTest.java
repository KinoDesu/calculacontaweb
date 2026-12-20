package dev.kinodesu.calculaconta.domain.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneySplitterTest {

    private static BigDecimal sum(List<BigDecimal> shares) {
        return shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void distributesRemainderCentsToFirstParts() {
        List<BigDecimal> shares = MoneySplitter.split(new BigDecimal("10.00"), 3);

        assertEquals(List.of(new BigDecimal("3.34"), new BigDecimal("3.33"), new BigDecimal("3.33")), shares);
        assertEquals(new BigDecimal("10.00"), sum(shares));
    }

    @Test
    void splitsEvenlyWhenDivisible() {
        List<BigDecimal> shares = MoneySplitter.split(new BigDecimal("100.00"), 4);

        assertEquals(4, shares.size());
        shares.forEach(share -> assertEquals(new BigDecimal("25.00"), share));
    }

    @Test
    void sumAlwaysMatchesTotal() {
        for (int parts = 1; parts <= 20; parts++) {
            for (String total : List.of("0.01", "0.10", "7.50", "59.70", "1234.56", "99999999.99")) {
                BigDecimal expected = new BigDecimal(total);
                assertEquals(expected, sum(MoneySplitter.split(expected, parts)), total + " / " + parts);
            }
        }
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> MoneySplitter.split(new BigDecimal("10.00"), 0));
        assertThrows(IllegalArgumentException.class, () -> MoneySplitter.split(new BigDecimal("-1.00"), 2));
        assertThrows(IllegalArgumentException.class, () -> MoneySplitter.split(null, 2));
    }
}
