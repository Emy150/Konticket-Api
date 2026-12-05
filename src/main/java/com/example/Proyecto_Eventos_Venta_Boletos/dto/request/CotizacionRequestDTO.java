package com.example.Proyecto_Eventos_Venta_Boletos.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CotizacionRequestDTO {

    @NotNull(message = "El ID del evento es obligatorio")
    private Long eventoId;

    @NotNull(message = "El ID del tipo de boleto es obligatorio")
    private Long tipoId;

    private String asientos;

    @Min(value = 1, message = "La cantidad mínima es 1 boleto")
    @Max(value = 8, message = "Puedes cotizar máximo 8 boletos por operación")
    @Builder.Default
    private Integer cantidad = 1;
}