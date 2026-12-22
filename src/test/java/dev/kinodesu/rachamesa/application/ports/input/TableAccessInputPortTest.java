package dev.kinodesu.rachamesa.application.ports.input;

import dev.kinodesu.rachamesa.application.ports.output.TableAccessOutputPort;
import dev.kinodesu.rachamesa.domain.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TableAccessInputPortTest {

    private final TableAccessOutputPort output = mock(TableAccessOutputPort.class);
    private final TableAccessInputPort access = new TableAccessInputPort(output);

    @Test
    void storesOnlyTheHashAndAcceptsTheIssuedKey() {
        UUID tableId = UUID.randomUUID();

        String key = access.issueKey(tableId);
        String hash = TableAccessInputPort.hash(key);

        verify(output).saveKey(hash, tableId);
        when(output.findTableIdByKeyHash(hash)).thenReturn(Optional.of(tableId));
        assertEquals(tableId, access.authenticate(key));
    }

    @Test
    void rejectsMissingAndUnknownKeys() {
        assertThrows(UnauthorizedException.class, () -> access.authenticate(null));
        assertThrows(UnauthorizedException.class, () -> access.authenticate("chave-desconhecida"));
    }
}
