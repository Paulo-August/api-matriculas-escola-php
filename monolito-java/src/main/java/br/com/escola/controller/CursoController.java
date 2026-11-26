package br.com.escola.controller;

import br.com.escola.model.Curso;
import br.com.escola.service.CursoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/cursos")
public final class CursoController extends BaseController {
    private final CursoService service = new CursoService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            switch (parameter(request, "acao")) {
                case "novo" -> {
                    request.setAttribute("form", Map.of("ativo", "true"));
                    view(request, response, "cursos/form");
                }
                case "editar" -> {
                    Curso curso = service.buscar(id(parameter(request, "id")));
                    if (curso == null) throw notFound("Curso");
                    request.setAttribute("form", form(curso));
                    view(request, response, "cursos/form");
                }
                case "excluir" -> rejectGetDeletion(response);
                case "" -> {
                    request.setAttribute("cursos", service.listar());
                    flash(request);
                    view(request, response, "cursos/lista");
                }
                default -> throw new WebException(400, "Ação desconhecida.");
            }
        } catch (Exception exception) {
            failure(request, response, exception, "erro");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = parameter(request, "acao");
        Map<String, String> form = submitted(request, "id", "nome", "descricao", "cargaHoraria", "vagas", "ativo");
        form.put("ativo", Boolean.toString("true".equals(parameter(request, "ativo"))));
        request.setAttribute("form", form);
        String errorView = "erro";
        try {
            checkCsrf(request);
            if ("excluir".equals(action)) {
                service.excluir(id(form.get("id")));
                redirect(request, response, "cursos", "Curso excluído com sucesso.");
                return;
            }
            if (!action.isEmpty() && !"salvar".equals(action)) throw new WebException(400, "Ação desconhecida.");
            errorView = "cursos/form";
            Curso curso = new Curso();
            curso.setId(optionalId(form.get("id")));
            curso.setNome(form.get("nome"));
            curso.setDescricao(form.get("descricao"));
            curso.setCargaHoraria(integer(form.get("cargaHoraria"), "Carga horária"));
            curso.setVagas(integer(form.get("vagas"), "Vagas"));
            curso.setAtivo(Boolean.parseBoolean(form.get("ativo")));
            service.salvar(curso);
            redirect(request, response, "cursos", "Curso salvo com sucesso.");
        } catch (Exception exception) {
            failure(request, response, exception, errorView);
        }
    }

    private Map<String, String> form(Curso curso) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("id", string(curso.getId()));
        form.put("nome", string(curso.getNome()));
        form.put("descricao", string(curso.getDescricao()));
        form.put("cargaHoraria", string(curso.getCargaHoraria()));
        form.put("vagas", string(curso.getVagas()));
        form.put("ativo", Boolean.toString(curso.isAtivo()));
        return form;
    }
}
