package br.com.escola.controller;

import br.com.escola.model.Aluno;
import br.com.escola.service.AlunoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/alunos")
public final class AlunoController extends BaseController {
    private final AlunoService service = new AlunoService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            switch (parameter(request, "acao")) {
                case "novo" -> {
                    request.setAttribute("form", Map.of("ativo", "true"));
                    view(request, response, "alunos/form");
                }
                case "editar" -> {
                    Aluno aluno = service.buscar(id(parameter(request, "id")));
                    if (aluno == null) throw notFound("Aluno");
                    request.setAttribute("form", form(aluno));
                    view(request, response, "alunos/form");
                }
                case "excluir" -> rejectGetDeletion(response);
                case "" -> {
                    request.setAttribute("alunos", service.listar());
                    flash(request);
                    view(request, response, "alunos/lista");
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
        Map<String, String> form = submitted(request, "id", "nome", "cpf", "email", "telefone", "dataNascimento", "ativo");
        form.put("ativo", Boolean.toString("true".equals(parameter(request, "ativo"))));
        request.setAttribute("form", form);
        String errorView = "erro";
        try {
            checkCsrf(request);
            if ("excluir".equals(action)) {
                service.excluir(id(form.get("id")));
                redirect(request, response, "alunos", "Aluno excluído com sucesso.");
                return;
            }
            if (!action.isEmpty() && !"salvar".equals(action)) throw new WebException(400, "Ação desconhecida.");
            errorView = "alunos/form";
            Aluno aluno = new Aluno();
            aluno.setId(optionalId(form.get("id")));
            aluno.setNome(form.get("nome"));
            aluno.setCpf(form.get("cpf"));
            aluno.setEmail(form.get("email"));
            aluno.setTelefone(form.get("telefone"));
            aluno.setDataNascimento(date(form.get("dataNascimento"), "Data de nascimento"));
            aluno.setAtivo(Boolean.parseBoolean(form.get("ativo")));
            service.salvar(aluno);
            redirect(request, response, "alunos", "Aluno salvo com sucesso.");
        } catch (Exception exception) {
            failure(request, response, exception, errorView);
        }
    }

    private Map<String, String> form(Aluno aluno) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("id", string(aluno.getId()));
        form.put("nome", string(aluno.getNome()));
        form.put("cpf", string(aluno.getCpf()));
        form.put("email", string(aluno.getEmail()));
        form.put("telefone", string(aluno.getTelefone()));
        form.put("dataNascimento", string(aluno.getDataNascimento()));
        form.put("ativo", Boolean.toString(aluno.isAtivo()));
        return form;
    }
}
