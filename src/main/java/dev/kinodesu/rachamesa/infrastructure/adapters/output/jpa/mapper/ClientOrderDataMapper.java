package dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.mapper;

import dev.kinodesu.rachamesa.domain.model.ClientOrder;
import dev.kinodesu.rachamesa.infrastructure.adapters.output.jpa.data.ClientOrderData;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ClientOrderDataMapper {

    @Mapping(target = "clientId", source = "orderClientId.clientId")
    @Mapping(target = "name", source = "clientData.name")
    @Mapping(target = "amount", source = "value")
    ClientOrder toEntity(ClientOrderData clientOrderData);
}
