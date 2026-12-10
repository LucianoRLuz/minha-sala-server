package br.senai.minha_sala.dto;

import java.util.List;

public record LotePedidoSalaResponse(
        Long id,
        String solicitante,
        String necessidade,
        List<PedidoSalaLoteItemResponse> pedidos
) {}
