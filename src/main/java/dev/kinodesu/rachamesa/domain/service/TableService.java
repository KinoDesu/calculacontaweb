package dev.kinodesu.rachamesa.domain.service;

import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;

import java.util.List;

public interface TableService {
    void validateTable(TableRequestDTO table);

    void validateTableClientQuantity(Integer quantity);

    void validateTableCode(String tableCode);

    void validateServicePercent(Integer servicePercent);

    /** Confere os nomes enviados ao atualizar a mesa. */
    void validateNewClients(int currentQuantity, int newQuantity, int registered, List<String> names);
}
