package br.senai.minha_sala;

import br.senai.minha_sala.repository.PedidoSalaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:pedido-sala-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PedidoSalaControllerTests {
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    @LocalServerPort
    private int port;

    @Autowired
    private PedidoSalaRepository pedidoSalaRepository;

    /** Fuso da regra de prazo padrão (SCRUM-234), no qual o servidor registra os pedidos. */
    private static final ZoneId FUSO_UNIDADE = ZoneId.of("America/Fortaleza");

    private final HttpClient client = HttpClient.newHttpClient();
    private long aulaId;

    /** Cria uma turma e uma aula para receber os pedidos de cada cenário. */
    @BeforeEach
    void prepararAula() throws Exception {
        pedidoSalaRepository.deleteAll();
        var turma = request("POST", "/turmas",
                "{\"nome\":\"Turma Pedidos\",\"curso\":\"Pedagogia\",\"quantidadeAlunos\":25}");
        assertThat(turma.statusCode()).isEqualTo(201);
        var aula = request("POST", "/aulas", "{\"turmaId\":" + id(turma.body()) + ",\"docente\":\"Ana\","
                + "\"data\":\"" + LocalDate.now().plusDays(7) + "\",\"inicio\":\"08:00\",\"fim\":\"10:00\"}");
        assertThat(aula.statusCode()).isEqualTo(201);
        aulaId = id(aula.body());
    }

    /** SCRUM-233: o pedido guarda a chegada original do e-mail e, à parte, quando foi digitado. */
    @Test
    void deveGuardarRecebimentoOriginalEMomentoDoRegistro() throws Exception {
        LocalDateTime antes = LocalDateTime.now(FUSO_UNIDADE).truncatedTo(ChronoUnit.SECONDS);
        var criado = request("POST", "/pedidos-sala", "{\"aulaId\":" + aulaId + ",\"solicitante\":\"Coordenação\","
                + "\"necessidade\":\"Sala com projetor\",\"recebidoEm\":\"2026-12-01T09:15:00\"}");

        assertThat(criado.statusCode()).isEqualTo(201);
        assertThat(criado.body()).contains("\"recebidoEm\":\"2026-12-01T09:15:00\"");
        String caminho = URI.create(criado.headers().firstValue("Location").orElseThrow()).getPath();
        assertThat(request("GET", caminho, null).body()).contains("\"recebidoEm\":\"2026-12-01T09:15:00\"");
        assertThat(request("GET", "/pedidos-sala/pendentes", null).body())
                .contains("\"recebidoEm\":\"2026-12-01T09:15:00\"", "\"registradoEm\":");

        var salvo = pedidoSalaRepository.findAll().getFirst();
        assertThat(salvo.getRecebidoEm()).isEqualTo(LocalDateTime.parse("2026-12-01T09:15:00"));
        assertThat(salvo.getRegistradoEm()).isAfterOrEqualTo(antes).isBeforeOrEqualTo(LocalDateTime.now(FUSO_UNIDADE));
    }

    /** Sem o recebimento informado, o pedido considera que chegou no momento em que foi digitado. */
    @Test
    void deveUsarMomentoDoRegistroQuandoRecebimentoNaoInformado() throws Exception {
        var criado = request("POST", "/pedidos-sala", "{\"aulaId\":" + aulaId + ",\"solicitante\":\"Coordenação\","
                + "\"necessidade\":\"Sala com projetor\"}");

        assertThat(criado.statusCode()).isEqualTo(201);
        var salvo = pedidoSalaRepository.findAll().getFirst();
        assertThat(salvo.getRecebidoEm()).isNotNull().isEqualTo(salvo.getRegistradoEm());
    }

    /** O recebimento não pode estar no futuro, e o pedido inválido não é gravado. */
    @Test
    void deveRejeitarRecebimentoNoFuturo() throws Exception {
        String futuro = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS).toString();
        var resposta = request("POST", "/pedidos-sala", "{\"aulaId\":" + aulaId + ",\"solicitante\":\"Coordenação\","
                + "\"necessidade\":\"Sala com projetor\",\"recebidoEm\":\"" + futuro + "\"}");

        assertThat(resposta.statusCode()).isEqualTo(400);
        assertThat(pedidoSalaRepository.count()).isZero();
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
