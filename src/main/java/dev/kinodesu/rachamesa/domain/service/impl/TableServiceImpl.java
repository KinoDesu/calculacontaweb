package dev.kinodesu.rachamesa.domain.service.impl;

import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.exception.InvalidValueException;
import dev.kinodesu.rachamesa.domain.service.TableService;
import org.springframework.stereotype.Component;

import java.util.List;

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

        List<String> names = table.getClientNames() == null ? List.of() : table.getClientNames();
        names.forEach(TableServiceImpl::validateClientName);

        // Na criação vão todos os nomes de uma vez (o primeiro é o de quem cria).
        if (table.getTableId() == null && names.size() != table.getClientQuantity()) {
            throw new InvalidValueException("Informe o nome de todas as pessoas da mesa");
        }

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
    public void validateNewClients(int currentQuantity, int newQuantity, int registered, List<String> names) {
        if (newQuantity < registered) {
            throw new InvalidValueException(
                    String.format("Já há %d pessoas cadastradas nesta mesa", registered));
        }

        boolean missingNames = names.isEmpty() && newQuantity > currentQuantity && newQuantity > registered;
        boolean wrongAmount = !names.isEmpty() && names.size() != newQuantity - registered;

        if (missingNames || wrongAmount) {
            throw new InvalidValueException("Informe o nome de cada pessoa nova na mesa");
        }
    }

    private static void validateClientName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidValueException("Nome de cliente inválido");
        }

        if (name.trim().length() > ClientServiceImpl.MAX_CLIENT_NAME_LENGTH) {
            throw new InvalidValueException("Nome de cliente muito longo");
        }
    }

    @Override
    public void validateServicePercent(Integer servicePercent) {
        if (servicePercent == null || servicePercent < 0 || servicePercent > 100) {
            throw new InvalidValueException("O serviço deve ficar entre 0 e 100%");
        }
    }

    @Override
    public void validateTableCode(String tableCode) {
        if (tableCode == null || tableCode.isBlank() || tableCode.trim().length() > MAX_TABLE_CODE_LENGTH) {
            throw new InvalidValueException("Código de mesa inválido");
        }
    }
}
