package com.example.Football_League_API.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResetCalendarioResponseDto {

    private Long temporadaId;
    private Integer palpitesRemovidos;
    private Integer eventosRemovidos;
    private Integer estatisticasRemovidas;
    private Integer partidasRemovidas;
    private Integer usuariosZerados;
    private Integer partidasCriadas;
}
