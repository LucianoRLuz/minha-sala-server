package br.senai.minha_sala.dto;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record RegraPrazoPedidoResponse(
        Long id,
        DayOfWeek diaSemana,
        LocalTime horarioLimite,
        String fuso,
        LocalDateTime vigenteDesde
) {}
