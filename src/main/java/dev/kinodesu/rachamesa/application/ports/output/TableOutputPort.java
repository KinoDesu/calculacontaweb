package dev.kinodesu.rachamesa.application.ports.output;

import dev.kinodesu.rachamesa.domain.model.Table;

import java.net.URI;
import java.util.UUID;

public interface TableOutputPort {
    void deleteAllOrdersByTableId(UUID tableId);

    Table createOrUpdateTable(Table table, URI redirectUrl);

    Table getTableById(UUID tableId);

    /** Igual a getTableById, travando a mesa até o fim da transação. */
    Table getTableByIdForUpdate(UUID tableId);

    Table getTableByCode(String tableCode);

    Table updateServicePercent(UUID tableId, int servicePercent);
}
