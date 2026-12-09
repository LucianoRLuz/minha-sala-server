package br.senai.minha_sala;

import br.senai.minha_sala.repository.PedidoSalaRepository;
import br.senai.minha_sala.repository.RegraPrazoPedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** SCRUM-234: configuração do prazo semanal pela API e marcação dos pedidos tardios. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:prazo-pedido-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PrazoPedidoControllerTests {
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    /** Aula numa segunda-feira; com a regra padrão, o limite é quinta-feira, 26/11/2026, às 18:00. */
    private static final String DATA_AULA = "2026-11-30";

    @LocalServerPort
    private int port;

    @Autowired
    private PedidoSalaRepository pedidoSalaRepository;

    @Autowired
    private RegraPrazoPedidoRepository regraPrazoPedidoRepository;

    private final HttpClient client = HttpClient.newHttpClient();
    private long aulaId;

    @BeforeEach
    void prepararAula() throws Exception {
        pedidoSalaRepository.deleteAll();
        regraPrazoPedidoRepository.deleteAll();
        var turma = request("POST", "/turmas",
                "{\"nome\":\"Turma Prazo\",\"curso\":\"Pedagogia\",\"quantidadeAlunos\":25}");
        assertThat(turma.statusCode()).isEqualTo(201);
        var aula = request("POST", "/aulas", "{\"turmaId\":" + id(turma.body()) + ",\"docente\":\"Ana\","
                + "\"data\":\"" + DATA_AULA + "\",\"inicio\":\"08:00\",\"fim\":\"10:00\"}");
        assertThat(aula.statusCode()).isEqualTo(201);
        aulaId = id(aula.body());
    }

    @Test
    void regraInicialEhQuintaFeiraNoFusoDaUnidade() throws Exception {
        var resposta = request("GET", "/prazo-pedidos-sala", null);

        assertThat(resposta.statusCode()).isEqualTo(200);
        assertThat(resposta.body()).contains("\"diaSemana\":\"THURSDAY\"", "\"horarioLimite\":\"18:00:00\"",
                "\"fuso\":\"America/Fortaleza\"");
    }

    @Test
    void equipeAlteraOPrazoPelaApiEAsRegrasAnterioresFicamNoHistorico() throws Exception {
        var alterada = request("PUT", "/prazo-pedidos-sala",
                "{\"diaSemana\":\"FRIDAY\",\"horarioLimite\":\"12:00\",\"fuso\":\"America/Fortaleza\"}");

        assertThat(alterada.statusCode()).isEqualTo(200);
        assertThat(request("GET", "/prazo-pedidos-sala", null).body())
                .contains("\"diaSemana\":\"FRIDAY\"", "\"horarioLimite\":\"12:00:00\"");
        String historico = request("GET", "/prazo-pedidos-sala/historico", null).body();
        assertThat(historico.indexOf("FRIDAY")).isLessThan(historico.indexOf("THURSDAY"));
        assertThat(regraPrazoPedidoRepository.count()).isEqualTo(2);
    }

    @Test
    void pedidoAntesOuNoLimiteNaoEhTardio() throws Exception {
        var antes = criarPedido("2026-11-26T17:59:59");
        var noLimite = criarPedido("2026-11-26T18:00:00");

        assertThat(antes.statusCode()).isEqualTo(201);
        assertThat(antes.body()).contains("\"tardio\":false", "\"prazoLimite\":\"2026-11-26T18:00:00\"");
        assertThat(noLimite.statusCode()).isEqualTo(201);
        assertThat(noLimite.body()).contains("\"tardio\":false");
    }

    @Test
    void pedidoDepoisDoLimiteEhAceitoEMarcadoComoTardio() throws Exception {
        var depois = criarPedido("2026-11-26T18:00:01");

        assertThat(depois.statusCode()).isEqualTo(201);
        assertThat(depois.body()).contains("\"tardio\":true");
        assertThat(request("GET", "/pedidos-sala/pendentes", null).body()).contains("\"tardio\":true");
    }

    @Test
    void pedidoAntecipadoNaoEhTardio() throws Exception {
        assertThat(criarPedido("2026-11-02T08:00:00").body()).contains("\"tardio\":false");
    }

    @Test
    void alteracaoDaRegraNaoReclassificaPedidosJaRegistrados() throws Exception {
        String sextaCedo = "2026-11-27T10:00:00";
        var antigo = criarPedido(sextaCedo);
        long regraAntiga = regraPrazoPedidoRepository.findFirstByOrderByIdDesc().orElseThrow().getId();
        request("PUT", "/prazo-pedidos-sala",
                "{\"diaSemana\":\"FRIDAY\",\"horarioLimite\":\"12:00\",\"fuso\":\"America/Fortaleza\"}");
        var novo = criarPedido(sextaCedo);

        assertThat(novo.body()).contains("\"tardio\":false", "\"prazoLimite\":\"2026-11-27T12:00:00\"");
        String caminhoAntigo = URI.create(antigo.headers().firstValue("Location").orElseThrow()).getPath();
        assertThat(request("GET", caminhoAntigo, null).body()).contains("\"tardio\":true",
                "\"prazoLimite\":\"2026-11-26T18:00:00\"", "\"regraPrazoId\":" + regraAntiga + ",");
    }

    @Test
    void regraInvalidaEhRejeitadaEAVigenteNaoMuda() throws Exception {
        assertThat(request("PUT", "/prazo-pedidos-sala",
                "{\"diaSemana\":\"FRIDAY\",\"horarioLimite\":\"12:00\",\"fuso\":\"Lua/Base\"}").statusCode())
                .isEqualTo(400);
        assertThat(request("PUT", "/prazo-pedidos-sala",
                "{\"diaSemana\":\"SEXTA\",\"horarioLimite\":\"12:00\",\"fuso\":\"America/Fortaleza\"}").statusCode())
                .isEqualTo(400);
        assertThat(request("PUT", "/prazo-pedidos-sala", "{\"diaSemana\":\"FRIDAY\"}").statusCode())
                .isEqualTo(400);
        assertThat(request("GET", "/prazo-pedidos-sala", null).body()).contains("\"diaSemana\":\"THURSDAY\"");
    }

    /**
     * Acesso não autorizado: quem registra o pedido não escolhe a classificação nem a regra, e não há
     * como reescrever uma regra antiga. Perfis de acesso ainda não existem (SCRUM-242).
     */
    @Test
    void clienteNaoConsegueForcarClassificacaoNemReescreverRegraAntiga() throws Exception {
        var pedido = request("POST", "/pedidos-sala", "{\"aulaId\":" + aulaId + ",\"solicitante\":\"Coordenação\","
                + "\"necessidade\":\"Sala com projetor\",\"recebidoEm\":\"2026-11-28T09:00:00\","
                + "\"tardio\":false,\"prazoLimite\":\"2026-12-31T23:59:00\",\"regraPrazoId\":999}");
        assertThat(pedido.statusCode()).isEqualTo(201);
        assertThat(pedido.body()).contains("\"tardio\":true", "\"prazoLimite\":\"2026-11-26T18:00:00\"")
                .doesNotContain("\"regraPrazoId\":999");

        long regraAntiga = regraPrazoPedidoRepository.findFirstByOrderByIdDesc().orElseThrow().getId();
        request("PUT", "/prazo-pedidos-sala", "{\"id\":" + regraAntiga
                + ",\"diaSemana\":\"SUNDAY\",\"horarioLimite\":\"23:00\",\"fuso\":\"America/Fortaleza\"}");
        assertThat(regraPrazoPedidoRepository.findById(regraAntiga).orElseThrow().getDiaSemana())
                .hasToString("THURSDAY");
        assertThat(request("PUT", "/prazo-pedidos-sala/" + regraAntiga,
                "{\"diaSemana\":\"SUNDAY\",\"horarioLimite\":\"23:00\",\"fuso\":\"America/Fortaleza\"}").statusCode())
                .isIn(404, 405);
    }

    private HttpResponse<String> criarPedido(String recebidoEm) throws Exception {
        return request("POST", "/pedidos-sala", "{\"aulaId\":" + aulaId + ",\"solicitante\":\"Coordenação\","
                + "\"necessidade\":\"Sala com projetor\",\"recebidoEm\":\"" + recebidoEm + "\"}");
    }

    private long id(String json) {
        Matcher m = ID.matcher(json);
        assertThat(m.find()).as("id em %s", json).isTrue();
        return Long.parseLong(m.group(1));
    }

    /** Envia uma requisição JSON ao servidor de teste e retorna sua resposta. */
    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build(), HttpResponse.BodyHandlers.ofString());
    }
}
