package br.senai.minha_sala;

import br.senai.minha_sala.model.RegraPrazoPedido;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** SCRUM-234: classificação dos pedidos pelo prazo semanal, sem banco nem servidor. */
class RegraPrazoPedidoTests {
    /** Segunda-feira; o limite padrão para essa semana é quinta-feira, 10/12/2026, às 18:00. */
    private static final LocalDate AULA = LocalDate.of(2026, 12, 14);
    private static final LocalDateTime LIMITE = LocalDateTime.of(2026, 12, 10, 18, 0);

    private final Clock relogio = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC);
    private final RegraPrazoPedido padrao = regra(DayOfWeek.THURSDAY, LocalTime.of(18, 0), "America/Fortaleza");

    @Test
    void limiteEhODiaConfiguradoNaSemanaAnteriorAAula() {
        assertThat(padrao.limiteParaAula(AULA)).isEqualTo(LIMITE);
        // Qualquer dia da mesma semana da aula, até o domingo, usa o mesmo limite.
        assertThat(padrao.limiteParaAula(LocalDate.of(2026, 12, 20))).isEqualTo(LIMITE);
        assertThat(padrao.limiteParaAula(LocalDate.of(2026, 12, 21))).isEqualTo(LIMITE.plusWeeks(1));
    }

    @Test
    void pedidoImediatamenteAntesDoLimiteEstaNoPrazo() {
        assertThat(padrao.isTardio(LIMITE.minusSeconds(1), AULA)).isFalse();
    }

    @Test
    void pedidoExatamenteNoLimiteEstaNoPrazo() {
        assertThat(padrao.isTardio(LIMITE, AULA)).isFalse();
    }

    @Test
    void pedidoImediatamenteDepoisDoLimiteEhTardio() {
        assertThat(padrao.isTardio(LIMITE.plusSeconds(1), AULA)).isTrue();
        assertThat(padrao.isTardio(LocalDateTime.of(2026, 12, 15, 9, 0), AULA)).isTrue();
    }

    @Test
    void pedidoAntecipadoEmSemanasEstaNoPrazo() {
        assertThat(padrao.isTardio(LocalDateTime.of(2026, 11, 2, 8, 0), AULA)).isFalse();
    }

    @Test
    void alteracaoDaRegraMudaOLimiteSemAfetarARegraAnterior() {
        RegraPrazoPedido sextaMeioDia = regra(DayOfWeek.FRIDAY, LocalTime.NOON, "America/Fortaleza");
        LocalDateTime quintaANoite = LocalDateTime.of(2026, 12, 10, 20, 0);

        assertThat(sextaMeioDia.limiteParaAula(AULA)).isEqualTo(LocalDateTime.of(2026, 12, 11, 12, 0));
        assertThat(sextaMeioDia.isTardio(quintaANoite, AULA)).isFalse();
        assertThat(padrao.isTardio(quintaANoite, AULA)).isTrue();
    }

    @Test
    void momentoAtualEhLidoNoFusoDaUnidade() {
        // 21:30 UTC são 18:30 em Fortaleza (UTC-3, depois do limite) e 17:30 em Manaus (UTC-4, antes do limite).
        Clock quintaNoite = Clock.fixed(Instant.parse("2026-12-10T21:30:00Z"), ZoneOffset.UTC);
        RegraPrazoPedido manaus = regra(DayOfWeek.THURSDAY, LocalTime.of(18, 0), "America/Manaus");

        assertThat(padrao.agora(quintaNoite)).isEqualTo(LocalDateTime.of(2026, 12, 10, 18, 30));
        assertThat(padrao.isTardio(padrao.agora(quintaNoite), AULA)).isTrue();
        assertThat(manaus.agora(quintaNoite)).isEqualTo(LocalDateTime.of(2026, 12, 10, 17, 30));
        assertThat(manaus.isTardio(manaus.agora(quintaNoite), AULA)).isFalse();
    }

    @Test
    void novaRegraRegistraInicioDaVigenciaNoFusoDaUnidade() {
        assertThat(padrao.getVigenteDesde()).isEqualTo(LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    private RegraPrazoPedido regra(DayOfWeek dia, LocalTime horario, String fuso) {
        return RegraPrazoPedido.nova(dia, horario, fuso, relogio);
    }
}
