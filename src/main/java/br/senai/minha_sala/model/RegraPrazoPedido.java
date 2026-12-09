package br.senai.minha_sala.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Prazo semanal para pedidos de sala: os pedidos para uma semana devem chegar até o dia e o horário
 * configurados na semana anterior, no fuso da unidade. Cada alteração cria uma nova regra e as antigas
 * nunca mudam, para que cada pedido continue apontando para a regra usada na sua classificação.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "regras_prazo_pedido")
public class RegraPrazoPedido {
    public static final DayOfWeek DIA_PADRAO = DayOfWeek.THURSDAY;
    public static final LocalTime HORARIO_PADRAO = LocalTime.of(18, 0);
    public static final String FUSO_PADRAO = "America/Fortaleza";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "dia_semana", nullable = false, updatable = false, length = 10)
    private DayOfWeek diaSemana;

    @Column(name = "horario_limite", nullable = false, updatable = false)
    private LocalTime horarioLimite;

    /** Identificador IANA do fuso da unidade, como America/Fortaleza. */
    @Column(nullable = false, updatable = false, length = 64)
    private String fuso;

    /** Quando a regra passou a valer, no fuso da própria regra. */
    @Column(name = "vigente_desde", nullable = false, updatable = false)
    private LocalDateTime vigenteDesde;

    /** Cria uma regra nova, ainda não salva, que passa a valer no momento atual do relógio. */
    public static RegraPrazoPedido nova(DayOfWeek diaSemana, LocalTime horarioLimite, String fuso, Clock relogio) {
        RegraPrazoPedido regra = new RegraPrazoPedido(null, diaSemana, horarioLimite, fuso, null);
        regra.vigenteDesde = regra.agora(relogio);
        return regra;
    }

    public ZoneId zona() {
        return ZoneId.of(fuso);
    }

    /** O momento atual no fuso da unidade. */
    public LocalDateTime agora(Clock relogio) {
        return LocalDateTime.now(relogio.withZone(zona()));
    }

    /**
     * Limite para pedidos de uma aula: o dia e o horário configurados na semana (de segunda a domingo)
     * anterior à semana da aula.
     */
    public LocalDateTime limiteParaAula(LocalDate dataAula) {
        LocalDate segundaDaSemanaAnterior = dataAula.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .minusWeeks(1);
        return segundaDaSemanaAnterior.with(TemporalAdjusters.nextOrSame(diaSemana)).atTime(horarioLimite);
    }

    /** Tardio é o pedido recebido depois do limite; chegar exatamente no limite ainda está no prazo. */
    public boolean isTardio(LocalDateTime recebidoEm, LocalDate dataAula) {
        return recebidoEm.isAfter(limiteParaAula(dataAula));
    }
}
