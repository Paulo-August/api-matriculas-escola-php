package br.com.escola.util;

import br.com.escola.dao.AlunoDAO;
import br.com.escola.dao.CursoDAO;
import br.com.escola.dao.MatriculaDAO;
import br.com.escola.model.Aluno;
import br.com.escola.model.Curso;
import br.com.escola.model.Matricula;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the real HttpClient transport against an in-process HTTP server. */
class ApiClientTest {
    private HttpServer server;
    private ApiClient client;
    private final BlockingQueue<Reply> replies = new LinkedBlockingQueue<>();
    private final BlockingQueue<Call> calls = new LinkedBlockingQueue<>();

    private record Reply(int status, String body) {}
    private record Call(String method, String target, String contentType, String body) {}

    private static final String ALUNO = """
            {"id":7,"nome":"Maria Integração","cpf":"52998224725","email":"maria@example.test",
             "telefone":null,"data_nascimento":"2000-05-02","ativo":true}
            """;
    private static final String CURSO = """
            {"id":8,"nome":"Programação PHP","descricao":null,"carga_horaria":40,"vagas":2,"ativo":true}
            """;
    private static final String MATRICULA = """
            {"id":9,"aluno_id":7,"curso_id":8,"data_matricula":"2026-01-10","status":"ATIVA","observacao":null}
            """;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api", exchange -> {
            calls.add(new Call(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
                    exchange.getRequestHeaders().getFirst("Content-Type"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            Reply reply = replies.poll();
            if (reply == null) {
                reply = new Reply(500, "Unexpected HTTP request");
            }
            byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(reply.status(), reply.status() == 204 ? -1 : bytes.length);
            if (reply.status() != 204) {
                exchange.getResponseBody().write(bytes);
            }
            exchange.close();
        });
        server.start();
        client = new ApiClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api"),
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void studentCreationSendsJsonAndReceivesGeneratedId() {
        replies.add(new Reply(201, "{\"data\":" + ALUNO + "}"));
        Aluno aluno = new Aluno();
        aluno.setNome("Maria Integração");
        aluno.setCpf("52998224725");
        aluno.setEmail("maria@example.test");
        aluno.setDataNascimento(LocalDate.of(2000, 5, 2));
        new AlunoDAO(client).salvar(aluno);

        Call call = calls.remove();
        JsonObject body = JsonParser.parseString(call.body()).getAsJsonObject();
        assertEquals("POST", call.method());
        assertEquals("/api/alunos", call.target());
        assertTrue(call.contentType().startsWith("application/json"));
        assertEquals("Maria Integração", body.get("nome").getAsString());
        assertEquals("2000-05-02", body.get("data_nascimento").getAsString());
        assertFalse(body.has("dataNascimento"));
        assertFalse(body.has("id"));
        assertTrue(body.get("telefone").isJsonNull());
        assertEquals(Long.valueOf(7), aluno.getId());
    }

    @Test
    void courseUpdateUsesPutAndExplicitSnakeCaseFields() {
        replies.add(new Reply(200, "{\"data\":" + CURSO + "}"));
        Curso curso = new Curso();
        curso.setId(8L);
        curso.setNome("Programação PHP");
        curso.setCargaHoraria(40);
        curso.setVagas(2);
        new CursoDAO(client).salvar(curso);

        Call call = calls.remove();
        JsonObject body = JsonParser.parseString(call.body()).getAsJsonObject();
        assertEquals("PUT", call.method());
        assertEquals("/api/cursos/8", call.target());
        assertEquals(40, body.get("carga_horaria").getAsInt());
        assertFalse(body.has("cargaHoraria"));
    }

    @Test
    void studentLookupParsesIsoDatesAndNullableFields() {
        replies.add(new Reply(200, "{\"data\":" + ALUNO + "}"));
        Aluno aluno = new AlunoDAO(client).buscar(7L);
        assertEquals(LocalDate.of(2000, 5, 2), aluno.getDataNascimento());
        assertNull(aluno.getTelefone());
        assertTrue(aluno.isAtivo());
    }

    @Test
    void missingRecordReturnsNullInsteadOfBlankBean() {
        replies.add(new Reply(404, "{\"error\":{\"code\":\"not_found\",\"message\":\"Registro não encontrado.\",\"details\":{}}}"));
        assertNull(client.find("alunos", 999L));
    }

    @Test
    void apiValidationDetailsRemainAvailableToThePage() {
        replies.add(new Reply(422, "{\"error\":{\"code\":\"validation_error\",\"message\":\"Dados inválidos.\",\"details\":{\"cpf\":\"CPF inválido.\"}}}"));
        ApiException exception = assertThrows(ApiException.class,
                () -> client.save("alunos", null, new JsonObject()));
        assertEquals(422, exception.getStatus());
        assertEquals("validation_error", exception.getCode());
        assertEquals("CPF inválido.", exception.getDetails().get("cpf"));
        assertTrue(exception.getMessage().contains("CPF inválido."));
        assertEquals(1, calls.size()); // Writes are never retried automatically.
    }

    @Test
    void vacancyConflictIsNotSwallowed() {
        replies.add(new Reply(409, "{\"error\":{\"code\":\"course_full\",\"message\":\"Não há vagas disponíveis.\",\"details\":{}}}"));
        ApiException exception = assertThrows(ApiException.class,
                () -> client.save("matriculas", null, new JsonObject()));
        assertEquals(409, exception.getStatus());
        assertTrue(exception.getMessage().contains("vagas"));
    }

    @Test
    void deletionAccepts204WithoutParsingAnEmptyJsonBody() {
        replies.add(new Reply(204, ""));
        client.delete("matriculas", 9L);
        Call call = calls.remove();
        assertEquals("DELETE", call.method());
        assertEquals("/api/matriculas/9", call.target());
        assertTrue(call.body().isEmpty());
    }

    @Test
    void listsConsumeAllApiPages() {
        replies.add(new Reply(200, "{\"data\":[{\"id\":1}],\"meta\":{\"page\":1,\"total_pages\":2}}"));
        replies.add(new Reply(200, "{\"data\":[{\"id\":2}],\"meta\":{\"page\":2,\"total_pages\":2}}"));
        List<JsonObject> records = client.listAll("alunos");
        assertEquals(2, records.size());
        assertEquals(2, records.get(1).get("id").getAsInt());
        assertEquals("/api/alunos?page=1&per_page=100", calls.remove().target());
        assertEquals("/api/alunos?page=2&per_page=100", calls.remove().target());
    }

    @Test
    void enrollmentListResolvesNamesWithoutPerRowRequests() {
        replies.add(new Reply(200, page(MATRICULA + "," + MATRICULA.replace("\"id\":9", "\"id\":10"))));
        replies.add(new Reply(200, page(ALUNO)));
        replies.add(new Reply(200, page(CURSO)));
        List<Matricula> records = new MatriculaDAO(client).listar();
        assertEquals(2, records.size());
        assertEquals("Maria Integração", records.get(0).getAluno().getNome());
        assertEquals("Programação PHP", records.get(0).getCurso().getNome());
        assertEquals(LocalDate.of(2026, 1, 10), records.get(0).getDataMatricula());
        assertEquals(3, calls.size());
    }

    @Test
    void nonJsonFailureDoesNotExposeRawServerContent() {
        replies.add(new Reply(503, "<html>internal stack trace</html>"));
        ApiException exception = assertThrows(ApiException.class, () -> client.listAll("alunos"));
        assertEquals(502, exception.getStatus());
        assertFalse(exception.getMessage().contains("stack trace"));
    }

    @Test
    void invalidBaseUrlAndIdsFailBeforeNetwork() {
        assertThrows(IllegalArgumentException.class,
                () -> new ApiClient(URI.create("file:///etc/passwd"), HttpClient.newHttpClient()));
        ApiException exception = assertThrows(ApiException.class, () -> client.find("alunos", 0L));
        assertEquals(422, exception.getStatus());
        assertTrue(calls.isEmpty());
    }

    private static String page(String records) {
        return "{\"data\":[" + records + "],\"meta\":{\"page\":1,\"total_pages\":1}}";
    }
}
