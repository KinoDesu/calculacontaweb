package dev.kinodesu.calculaconta.domain.service;

import dev.kinodesu.calculaconta.domain.entity.TableRequestDTO;

public interface TableService {
    void validateTable(TableRequestDTO table);

    void validateTableClientQuantity(Integer quantity);

    void validateTableCode(String tableCode);
}
