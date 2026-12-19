package dev.kinodesu.calculaconta.domain.service.impl;

import dev.kinodesu.calculaconta.domain.entity.TableRequestDTO;
import dev.kinodesu.calculaconta.domain.exception.InvalidValueException;
import dev.kinodesu.calculaconta.domain.service.TableService;
import org.springframework.stereotype.Component;

@Component
public class TableServiceImpl implements TableService {

    static final int MIN_CLIENT_QUANTITY = 2;
    static final int MAX_CLIENT_QUANTITY = 100;
    static final int MAX_TABLE_NAME_LENGTH = 50;
    static final int MAX_TABLE_CODE_LENGTH = 20;

    @Override
    public void validateTable(TableRequestDTO table) {
        if (table == null) {
            throw new InvalidValueException("Mesa inválida");
        }

        if (table.getTableName() == null || table.getTableName().isBlank()) {
            throw new InvalidValueException("Nome da mesa inválido");
        }

        if (table.getTableName().trim().length() > MAX_TABLE_NAME_LENGTH) {
            throw new InvalidValueException("Nome da mesa muito longo");
        }

        validateTableClientQuantity(table.getClientQuantity());

        // O QR code só é gerado na criação, e precisa do endereço para onde ele aponta.
        if (table.getTableId() == null && table.getRedirectUrl() == null) {
            throw new InvalidValueException("Endereço de redirecionamento da mesa é obrigatório");
        }
    }

    @Override
    public void validateTableClientQuantity(Integer quantity) {
        if (quantity == null || quantity < MIN_CLIENT_QUANTITY || quantity > MAX_CLIENT_QUANTITY) {
            throw new InvalidValueException("Valor inválido para quantidade de clientes na mesa");
        }
    }

    @Override
    public void validateTableCode(String tableCode) {
        if (tableCode == null || tableCode.isBlank() || tableCode.trim().length() > MAX_TABLE_CODE_LENGTH) {
            throw new InvalidValueException("Código de mesa inválido");
        }
    }
}
