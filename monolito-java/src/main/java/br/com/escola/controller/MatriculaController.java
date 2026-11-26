package br.com.escola.controller;

import br.com.escola.model.Aluno;
import br.com.escola.model.Curso;
import br.com.escola.model.Matricula;
import br.com.escola.model.StatusMatricula;
import br.com.escola.service.AlunoService;
import br.com.escola.service.CursoService;
import br.com.escola.service.MatriculaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/matriculas")
public final class MatriculaController extends BaseController {
    private final MatriculaService service = new MatriculaService();
    private final AlunoService alunos = new AlunoService();
    private final CursoService cursos = new CursoService();

    private void options(HttpServletRequest request) {
        request.setAttribute("alunos", alunos.listar());
        request.setAttribute("cursos", cursos.listar());
        request.setAttribute("statusOptions", StatusMatricula.values());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            switch (parameter(request, "acao")) {
                case "novo" -> {
                    request.setAttribute("form", Map.of("status", "ATIVA", "dataMatricula", string(request.getAttribute("dateToday"))));
                    options(request);
                    view(request, response, "matriculas/form");
                }
                case "editar" -> {
                    Matricula matricula = service.buscar(id(parameter(request, "id")));
                    if (matricula == null) throw notFound("Matrícula");
                    request.setAttribute("form", form(matricula));
                    options(request);
                    view(request, response, "matriculas/form");
                }
                case "excluir" -> rejectGetDeletion(response);
                case "" -> {
                    request.setAttribute("matriculas", service.listar());
                    flash(request);
                    view(request, response, "matriculas/lista");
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
        Map<String, String> form = submitted(request, "id", "alunoId", "cursoId", "dataMatricula", "status", "observacao");
        request.setAttribute("form", form);
        boolean editingForm = false;
        try {
            checkCsrf(request);
            if ("excluir".equals(action)) {
                service.excluir(id(form.get("id")));
                redirect(request, response, "matriculas", "Matrícula excluída com sucesso.");
                return;
            }
            if (!action.isEmpty() && !"salvar".equals(action)) throw new WebException(400, "Ação desconhecida.");
            editingForm = true;
            Matricula matricula = new Matricula();
            matricula.setId(optionalId(form.get("id")));
            Aluno aluno = new Aluno();
            aluno.setId(referenceId(form.get("alunoId"), "Selecione um aluno válido."));
            Curso curso = new Curso();
            curso.setId(referenceId(form.get("cursoId"), "Selecione um curso válido."));
            matricula.setAluno(aluno);
            matricula.setCurso(curso);
            matricula.setDataMatricula(date(form.get("dataMatricula"), "Data da matrícula"));
            try {
                matricula.setStatus(StatusMatricula.valueOf(form.get("status")));
            } catch (IllegalArgumentException exception) {
                throw new WebException(422, "Selecione um status válido para a matrícula.");
            }
            matricula.setObservacao(form.get("observacao"));
            service.salvar(matricula);
            redirect(request, response, "matriculas", "Matrícula salva com sucesso.");
        } catch (Exception exception) {
            if (editingForm) {
                try {
                    options(request);
                } catch (Exception optionsException) {
                    failure(request, response, exception, "erro");
                    return;
                }
            }
            failure(request, response, exception, editingForm ? "matriculas/form" : "erro");
        }
    }

    private Long referenceId(String raw, String message) {
        try {
            return id(raw);
        } catch (WebException exception) {
            throw new WebException(422, message);
        }
    }

    private Map<String, String> form(Matricula matricula) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("id", string(matricula.getId()));
        form.put("alunoId", string(matricula.getAluno().getId()));
        form.put("cursoId", string(matricula.getCurso().getId()));
        form.put("dataMatricula", string(matricula.getDataMatricula()));
        form.put("status", string(matricula.getStatus()));
        form.put("observacao", string(matricula.getObservacao()));
        return form;
    }
}
