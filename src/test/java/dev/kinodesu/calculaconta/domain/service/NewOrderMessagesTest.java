package dev.kinodesu.calculaconta.domain.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NewOrderMessagesTest {

    @Test
    void participantMessageFollowsTemplate() {
        var message = NewOrderMessages.forParticipant("Bar do Zé", "Chopp", new BigDecimal("30.00"), 3, new BigDecimal("10.00"));

        assertEquals("Bar do Zé: Chopp. Boa pedida!", message.title());
        assertEquals("Parece que você fez o pedido de Chopp no valor de R$ 30,00. Boa pedida! "
                + "O valor unitário para você, dividindo com 3 pessoas, fica em R$ 10,00. Aproveite seu pedido!", message.body());
    }

    @Test
    void participantAloneDoesNotMentionSplit() {
        var message = NewOrderMessages.forParticipant("Mesa", "Água", new BigDecimal("5.00"), 1, new BigDecimal("5.00"));

        assertEquals("Parece que você fez o pedido de Água no valor de R$ 5,00. Boa pedida! "
                + "O valor para você fica em R$ 5,00. Aproveite seu pedido!", message.body());
    }

    @Test
    void othersMessageFollowsTemplate() {
        var message = NewOrderMessages.forOthers("Bar do Zé", "Porção", new BigDecimal("42.50"), 4);

        assertEquals("Bar do Zé: Parece que fizeram um pedido novo!", message.title());
        assertEquals("Parece que seus amigos fizeram o pedido de Porção no valor de R$ 42,50 para 4 pessoas. Uma ótima escolha!", message.body());
    }
}
