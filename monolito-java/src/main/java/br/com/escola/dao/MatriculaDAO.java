package br.com.escola.dao;

import br.com.escola.model.Aluno;
import br.com.escola.model.Curso;
import br.com.escola.model.Matricula;
import br.com.escola.util.ApiClient;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Matrículas vêm da API; pais são carregados em lote para renderizar as JSPs. */
public class MatriculaDAO {
    private final ApiClient api;
    private final AlunoDAO alunos;
    private final CursoDAO cursos;

    public MatriculaDAO() {
        this(new ApiClient());
    }

    public MatriculaDAO(ApiClient api) {
        this.api = Objects.requireNonNull(api);
        this.alunos = new AlunoDAO(api);
        this.cursos = new CursoDAO(api);
    }

    public List<Matricula> listar() {
        List<JsonObject> rows = api.listAll("matriculas");
        List<Matricula> matriculas = new ArrayList<>();
        if (rows.isEmpty()) {
            return matriculas;
        }
        // Cada coleção é paginada pelo cliente HTTP; não há consulta por linha.
        Map<Long, Aluno> alunosPorId = new HashMap<>();
        for (Aluno aluno : alunos.listar()) {
            alunosPorId.put(aluno.getId(), aluno);
        }
        Map<Long, Curso> cursosPorId = new HashMap<>();
        for (Curso curso : cursos.listar()) {
            cursosPorId.put(curso.getId(), curso);
        }
        for (JsonObject row : rows) {
            Long alunoId = row.get("aluno_id").getAsLong();
            Long cursoId = row.get("curso_id").getAsLong();
            matriculas.add(JsonModels.matricula(row,
                alunoOuReferencia(alunosPorId.get(alunoId), alunoId),
                cursoOuReferencia(cursosPorId.get(cursoId), cursoId)));
        }
        matriculas.sort(Comparator.comparing(Matricula::getId).reversed());
        return matriculas;
    }

    public Matricula buscar(Long id) {
        JsonObject row = api.find("matriculas", id);
        if (row == null) {
            return null;
        }
        Long alunoId = row.get("aluno_id").getAsLong();
        Long cursoId = row.get("curso_id").getAsLong();
        return JsonModels.matricula(row,
            alunoOuReferencia(alunos.buscar(alunoId), alunoId),
            cursoOuReferencia(cursos.buscar(cursoId), cursoId));
    }

    public void salvar(Matricula matricula) {
        Objects.requireNonNull(matricula, "Matrícula é obrigatória.");
        JsonObject saved = api.save("matriculas", matricula.getId(), JsonModels.matriculaPayload(matricula));
        matricula.setId(saved.get("id").getAsLong());
    }

    public void excluir(Long id) {
        api.delete("matriculas", id);
    }

    // Uma exclusão concorrente após a listagem não impede a tela de ser exibida.
    private static Aluno alunoOuReferencia(Aluno aluno, Long id) {
        if (aluno != null) {
            return aluno;
        }
        Aluno referencia = new Aluno();
        referencia.setId(id);
        referencia.setNome("Aluno #" + id);
        return referencia;
    }

    private static Curso cursoOuReferencia(Curso curso, Long id) {
        if (curso != null) {
            return curso;
        }
        Curso referencia = new Curso();
        referencia.setId(id);
        referencia.setNome("Curso #" + id);
        return referencia;
    }
}
