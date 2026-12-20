package dev.kinodesu.calculaconta.domain.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Textos (pt-BR) das notificações de pedido novo. Lógica pura, sem dependências. */
public final class NewOrderMessages {

    public record Message(String title, String body) {
    }

    private NewOrderMessages() {
    }

    public static String money(BigDecimal value) {
        // O formato de moeda usa espaço não separável; troca por espaço comum.
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(value).replace('\u00a0', ' ');
    }

    public static String people(int count) {
        return count == 1 ? "1 pessoa" : count + " pessoas";
    }

    /** Para quem faz parte do pedido. {@code share} é a parte dessa pessoa. */
    public static Message forParticipant(String tableName, String itemName, BigDecimal itemTotal,
                                         int participants, BigDecimal share) {
        String title = tableName + ": " + itemName + ". Boa pedida!";

        String split = participants > 1
                ? "O valor unitário para você, dividindo com " + people(participants) + ", fica em " + money(share) + ". "
                : "O valor para você fica em " + money(share) + ". ";

        String body = "Parece que você fez o pedido de " + itemName + " no valor de " + money(itemTotal)
                + ". Boa pedida! " + split + "Aproveite seu pedido!";

        return new Message(title, body);
    }

    /** Para quem não faz parte do pedido. */
    public static Message forOthers(String tableName, String itemName, BigDecimal itemTotal, int participants) {
        String title = tableName + ": Parece que fizeram um pedido novo!";

        String body = "Parece que seus amigos fizeram o pedido de " + itemName + " no valor de " + money(itemTotal)
                + " para " + people(participants) + ". Uma ótima escolha!";

        return new Message(title, body);
    }
}
