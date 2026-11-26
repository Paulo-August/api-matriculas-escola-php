package br.com.escola.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** HTTP boundary shared by the Java monolith's DAO adapters. No JDBC is used here. */
public final class ApiClient {
    private static final Set<String> RESOURCES = Set.of("alunos", "cursos", "matriculas");
    private static final HttpClient SHARED_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private final URI baseUri;
    private final HttpClient http;

    public ApiClient() {
        this(URI.create(configuredBaseUrl()), SHARED_HTTP);
    }

    /** Injectable HTTP transport and URL allow integration tests against a local mock server. */
    public ApiClient(URI baseUri, HttpClient http) {
        if (baseUri == null || http == null || baseUri.getHost() == null
                || !("http".equals(baseUri.getScheme()) || "https".equals(baseUri.getScheme()))
                || baseUri.getQuery() != null || baseUri.getFragment() != null
                || baseUri.getUserInfo() != null) {
            throw new IllegalArgumentException("API_BASE_URL deve ser uma URL HTTP(S) absoluta, sem credenciais ou parâmetros.");
        }
        this.baseUri = URI.create(baseUri.toString().replaceAll("/+$", ""));
        this.http = http;
    }

    private static String configuredBaseUrl() {
        String value = System.getenv("API_BASE_URL");
        return value == null || value.isBlank() ? "http://localhost:8080/api" : value.trim();
    }

    public List<JsonObject> listAll(String resource) {
        checkResource(resource);
        List<JsonObject> result = new ArrayList<>();
        int pages = 1;
        for (int page = 1; page <= pages; page++) {
            JsonObject envelope = exchange("GET", "/" + resource + "?page=" + page + "&per_page=100", null, 200);
            try {
                JsonArray data = envelope.getAsJsonArray("data");
                JsonObject meta = envelope.getAsJsonObject("meta");
                if (data == null || meta == null || meta.get("page").getAsInt() != page) {
                    throw invalidResponse();
                }
                if (page == 1) {
                    // Freeze the page count: continuous inserts must not create an endless request.
                    pages = meta.get("total_pages").getAsInt();
                    if (pages < 0 || pages > 1000000) {
                        throw invalidResponse();
                    }
                }
                for (JsonElement record : data) {
                    if (!record.isJsonObject()) {
                        throw invalidResponse();
                    }
                    result.add(record.getAsJsonObject());
                }
            } catch (IllegalStateException | ClassCastException | NullPointerException | NumberFormatException exception) {
                throw invalidResponse();
            }
        }
        return result;
    }

    public JsonObject find(String resource, Long id) {
        checkResource(resource);
        checkId(id);
        try {
            return dataObject(exchange("GET", "/" + resource + "/" + id, null, 200));
        } catch (ApiException exception) {
            if (exception.getStatus() == 404) {
                return null;
            }
            throw exception;
        }
    }

    public JsonObject save(String resource, Long id, JsonObject data) {
        checkResource(resource);
        if (data == null) {
            throw new IllegalArgumentException("Dados do registro são obrigatórios.");
        }
        if (id == null) {
            return dataObject(exchange("POST", "/" + resource, data, 201));
        }
        checkId(id);
        return dataObject(exchange("PUT", "/" + resource + "/" + id, data, 200));
    }

    public void delete(String resource, Long id) {
        checkResource(resource);
        checkId(id);
        exchange("DELETE", "/" + resource + "/" + id, null, 204);
    }

    private JsonObject exchange(String method, String path, JsonObject body, int expectedStatus) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUri + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json; charset=utf-8")
                    .method(method, HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        }

        final HttpResponse<String> response;
        try {
            // Writes are intentionally not retried: a timed-out request may already have committed.
            response = http.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "api_interrupted", "A comunicação com a API foi interrompida. Consulte o cadastro antes de tentar salvar novamente.");
        } catch (IOException exception) {
            throw new ApiException(503, "api_unavailable", "Não foi possível comunicar com a API. Verifique sua disponibilidade e consulte o cadastro antes de repetir uma gravação.");
        }

        if (response.statusCode() == expectedStatus && expectedStatus == 204) {
            return new JsonObject();
        }

        JsonObject envelope;
        try {
            JsonElement parsed = JsonParser.parseString(response.body());
            if (!parsed.isJsonObject()) {
                throw invalidResponse();
            }
            envelope = parsed.getAsJsonObject();
        } catch (JsonParseException | IllegalStateException exception) {
            throw invalidResponse();
        }

        if (response.statusCode() != expectedStatus) {
            throw apiError(response.statusCode(), envelope);
        }
        return envelope;
    }

    private static ApiException apiError(int status, JsonObject envelope) {
        try {
            JsonObject error = envelope.getAsJsonObject("error");
            if (error == null || !error.has("message") || !error.has("code") || status < 400 || status > 599) {
                return invalidResponse();
            }
            Map<String, String> details = new LinkedHashMap<>();
            if (error.has("details") && error.get("details").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : error.getAsJsonObject("details").entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        details.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }
            return new ApiException(status, error.get("code").getAsString(), error.get("message").getAsString(), details);
        } catch (IllegalStateException | ClassCastException | UnsupportedOperationException exception) {
            return invalidResponse();
        }
    }

    private static JsonObject dataObject(JsonObject envelope) {
        if (!envelope.has("data") || !envelope.get("data").isJsonObject()) {
            throw invalidResponse();
        }
        return envelope.getAsJsonObject("data");
    }

    private static void checkResource(String resource) {
        if (!RESOURCES.contains(resource)) {
            throw new IllegalArgumentException("Recurso da API inválido.");
        }
    }

    private static void checkId(Long id) {
        if (id == null || id < 1 || id > 4294967295L) {
            throw new ApiException(422, "validation_error", "O identificador deve ser um inteiro entre 1 e 4294967295.");
        }
    }

    private static ApiException invalidResponse() {
        return new ApiException(502, "invalid_api_response", "A API retornou uma resposta inválida. Tente novamente mais tarde.");
    }
}
