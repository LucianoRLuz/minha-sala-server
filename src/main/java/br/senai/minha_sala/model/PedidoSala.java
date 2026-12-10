package br.senai.minha_sala.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pedidos_sala")
public class PedidoSala {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private LotePedidoSala lote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aula_id", nullable = false)
    private Aula aula;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Column(nullable = false)
    private LocalTime inicio;

    @Column(nullable = false)
    private LocalTime fim;

    @Column(nullable = false, length = 255)
    private String solicitante;

    @Column(nullable = false, length = 1000)
    private String necessidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPedido status;

    /** Quando a mensagem com o pedido chegou (por exemplo, o e-mail recebido pela secretaria). */
    @Column(name = "recebido_em", nullable = false)
    private LocalDateTime recebidoEm;

    /** Quando o pedido foi digitado no sistema. Definido pelo servidor e nunca alterado. */
    @Column(name = "registrado_em", nullable = false, updatable = false)
    private LocalDateTime registradoEm;

    /** Regra de prazo vigente quando o pedido foi registrado. Pedidos anteriores à SCRUM-234 não têm. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regra_prazo_id", updatable = false)
    private RegraPrazoPedido regraPrazo;

    /** Limite calculado pela regra para a semana da aula, no fuso da unidade. */
    @Column(name = "prazo_limite", updatable = false)
    private LocalDateTime prazoLimite;

    /** Recebido depois do limite. O pedido continua aceito; a marcação só o identifica. */
    @Column(nullable = false, updatable = false)
    private boolean tardio;
}
