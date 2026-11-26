package br.com.escola.controller;

import br.com.escola.util.ApiException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** HTTP helpers shared by the controllers; persistence stays in the services. */
abstract class BaseController extends HttpServlet {
    protected String parameter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value;
    }

    protected Map<String, String> submitted(HttpServletRequest request, String... fields) {
        Map<String, String> form = new LinkedHashMap<>();
        for (String field : fields) {
            form.put(field, parameter(request, field));
        }
        return form;
    }

    protected Long optionalId(String raw) {
        return raw.isBlank() ? null : id(raw);
    }

    protected long id(String raw) {
        if (!raw.matches("[1-9][0-9]{0,9}")) {
            throw new WebException(400, "Identificador inválido.");
        }
        long value = Long.parseLong(raw);
        if (value > 4294967295L) {
            throw new WebException(400, "Identificador inválido.");
        }
        return value;
    }

    protected int integer(String raw, String label) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            throw new WebException(422, label + ": informe um número inteiro válido.");
        }
    }

    protected LocalDate date(String raw, String label) {
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException exception) {
            throw new WebException(422, label + ": informe uma data válida.");
        }
    }

    protected String string(Object value) {
        return value == null ? "" : value.toString();
    }

    protected void checkCsrf(HttpServletRequest request) {
        String expected = (String) request.getSession().getAttribute("csrfToken");
        String supplied = parameter(request, "csrfToken");
        if (expected == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new WebException(403, "O formulário expirou ou não é válido. Abra a página novamente e tente outra vez.");
        }
    }

    protected void view(HttpServletRequest request, HttpServletResponse response, String name)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
    }

    protected void flash(HttpServletRequest request) {
        Object message = request.getSession().getAttribute("successMessage");
        request.getSession().removeAttribute("successMessage");
        request.setAttribute("sucesso", message);
    }

    protected void redirect(HttpServletRequest request, HttpServletResponse response, String resource, String message) {
        request.getSession().setAttribute("successMessage", message);
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", response.encodeRedirectURL(request.getContextPath() + "/" + resource));
    }

    protected void failure(HttpServletRequest request, HttpServletResponse response, Exception exception, String target)
            throws ServletException, IOException {
        int status;
        String message;
        if (exception instanceof ApiException apiException) {
            status = apiException.getStatus();
            message = apiException.getMessage();
        } else if (exception instanceof WebException webException) {
            status = webException.status;
            message = webException.getMessage();
        } else {
            log("Unexpected web request failure", exception);
            status = 500;
            message = "Não foi possível concluir a solicitação. Tente novamente em instantes.";
        }
        response.setStatus(status);
        request.setAttribute("erro", message);
        request.setAttribute("statusCode", status);
        view(request, response, target);
    }

    protected WebException notFound(String label) {
        return new WebException(404, label + " não encontrado.");
    }

    protected void rejectGetDeletion(HttpServletResponse response) {
        response.setHeader("Allow", "POST");
        throw new WebException(405, "Para excluir um registro, utilize o botão Excluir na listagem.");
    }

    protected static final class WebException extends RuntimeException {
        private final int status;

        WebException(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
