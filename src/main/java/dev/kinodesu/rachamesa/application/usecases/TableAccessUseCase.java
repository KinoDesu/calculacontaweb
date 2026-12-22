package dev.kinodesu.rachamesa.application.usecases;

import java.util.UUID;

public interface TableAccessUseCase {
    /** Gera uma chave nova para a mesa e a devolve em texto puro (única vez). */
    String issueKey(UUID tableId);

    /** Mesa dona da chave; lança UnauthorizedException se a chave não vale. */
    UUID authenticate(String key);

    boolean clientBelongsTo(UUID clientId, UUID tableId);

    boolean orderBelongsTo(UUID orderId, UUID tableId);

    void registerActivity(UUID tableId);
}
