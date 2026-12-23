package dev.kinodesu.rachamesa.domain.service.impl;

import dev.kinodesu.rachamesa.domain.entity.ClientRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TableAndClientServiceImplTest {

    private final TableServiceImpl tableService = new TableServiceImpl();
    private final ClientServiceImpl clientService = new ClientServiceImpl();

    private static TableRequestDTO newTable() {
        TableRequestDTO table = new TableRequestDTO();
        table.setTableName("Mesa 1");
        table.setClientQuantity(4);
        table.setClientNames(List.of("Ana", "Bia", "Caio", "Duda"));
        table.setRedirectUrl(URI.create("exp://host:8081/--/"));
        return table;
    }

    @Test
    void acceptsValidNewTable() {
        assertDoesNotThrow(() -> tableService.validateTable(newTable()));
    }

    @Test
    void updateDoesNotRequireRedirectUrl() {
        TableRequestDTO update = newTable();
        update.setTableId(UUID.randomUUID());
        update.setRedirectUrl(null);

        assertDoesNotThrow(() -> tableService.validateTable(update));
    }

    @Test
    void newTableRequiresRedirectUrl() {
        TableRequestDTO table = newTable();
        table.setRedirectUrl(null);

        assertThrows(InvalidValueException.class, () -> tableService.validateTable(table));
    }

    @Test
    void rejectsInvalidTableNameAndQuantity() {
        TableRequestDTO blank = newTable();
        blank.setTableName(" ");
        assertThrows(InvalidValueException.class, () -> tableService.validateTable(blank));

        TableRequestDTO few = newTable();
        few.setClientQuantity(1);
        assertThrows(InvalidValueException.class, () -> tableService.validateTable(few));

        TableRequestDTO many = newTable();
        many.setClientQuantity(TableServiceImpl.MAX_CLIENT_QUANTITY + 1);
        assertThrows(InvalidValueException.class, () -> tableService.validateTable(many));
    }

    @Test
    void newTableRequiresEveryName() {
        TableRequestDTO table = newTable();
        table.setClientNames(List.of("Ana"));

        assertThrows(InvalidValueException.class, () -> tableService.validateTable(table));
    }

    @Test
    void increasingQuantityRequiresTheMissingNames() {
        assertDoesNotThrow(() -> tableService.validateNewClients(2, 3, 2, List.of("Caio")));
        assertDoesNotThrow(() -> tableService.validateNewClients(3, 3, 2, List.of()));
        assertThrows(InvalidValueException.class, () -> tableService.validateNewClients(2, 3, 2, List.of()));
        assertThrows(InvalidValueException.class, () -> tableService.validateNewClients(3, 2, 3, List.of()));
    }

    @Test
    void servicePercentMustBeBetweenZeroAndOneHundred() {
        assertDoesNotThrow(() -> tableService.validateServicePercent(0));
        assertDoesNotThrow(() -> tableService.validateServicePercent(100));
        assertThrows(InvalidValueException.class, () -> tableService.validateServicePercent(-1));
        assertThrows(InvalidValueException.class, () -> tableService.validateServicePercent(101));
        assertThrows(InvalidValueException.class, () -> tableService.validateServicePercent(null));
    }

    @Test
    void rejectsBlankTableCode() {
        assertThrows(InvalidValueException.class, () -> tableService.validateTableCode(" "));
        assertThrows(InvalidValueException.class, () -> tableService.validateTableCode(null));
        assertDoesNotThrow(() -> tableService.validateTableCode("ABC23"));
    }

    @Test
    void validatesClientName() {
        ClientRequestDTO ok = new ClientRequestDTO();
        ok.setName("Leonardo");
        assertDoesNotThrow(() -> clientService.validateClient(ok));

        ClientRequestDTO blank = new ClientRequestDTO();
        blank.setName(" ");
        assertThrows(InvalidValueException.class, () -> clientService.validateClient(blank));

        ClientRequestDTO tooLong = new ClientRequestDTO();
        tooLong.setName("x".repeat(ClientServiceImpl.MAX_CLIENT_NAME_LENGTH + 1));
        assertThrows(InvalidValueException.class, () -> clientService.validateClient(tooLong));
    }
}
