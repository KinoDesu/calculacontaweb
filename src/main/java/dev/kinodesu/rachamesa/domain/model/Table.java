package dev.kinodesu.rachamesa.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Table {
    private UUID tableId;
    private String name;
    private String code;
    private byte[] qrCode;
    private int clientQuantity;
    private int servicePercent;
}
