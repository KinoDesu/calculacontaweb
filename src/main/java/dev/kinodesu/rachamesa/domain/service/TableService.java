package dev.kinodesu.rachamesa.domain.service;

import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;

public interface TableService {
    void validateTable(TableRequestDTO table);

    void validateTableClientQuantity(Integer quantity);

    void validateTableCode(String tableCode);
}
