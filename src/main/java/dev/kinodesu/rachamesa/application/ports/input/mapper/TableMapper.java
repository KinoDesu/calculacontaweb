package dev.kinodesu.rachamesa.application.ports.input.mapper;

import dev.kinodesu.rachamesa.domain.entity.TableRequestDTO;
import dev.kinodesu.rachamesa.domain.entity.TableResponseDTO;
import dev.kinodesu.rachamesa.domain.model.Table;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TableMapper {

    @Mapping(target = "tableId", source = "tableId")
    @Mapping(target = "name", source = "name")
    @Mapping(target = "code", source = "code")
    @Mapping(target = "clientQuantity", source = "clientQuantity")
    TableResponseDTO toResponse(Table clientOrder);

    @Mapping(target = "tableId", source = "tableId")
    @Mapping(target = "name", source = "tableName")
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "clientQuantity", source = "clientQuantity")
    @Mapping(target = "qrCode", ignore = true)
    @Mapping(target = "servicePercent", ignore = true)
    Table toEntity(TableRequestDTO tableResponseDTO);
}
