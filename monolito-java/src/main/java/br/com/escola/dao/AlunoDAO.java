package br.com.escola.dao;

import br.com.escola.model.Aluno;
import br.com.escola.util.ApiClient;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Adaptador de persistência: o monólito acessa alunos pela API REST. */
public class AlunoDAO {
    private final ApiClient api;

    public AlunoDAO() {
        this(new ApiClient());
    }

    public AlunoDAO(ApiClient api) {
        this.api = Objects.requireNonNull(api);
    }

    public List<Aluno> listar() {
        List<Aluno> records = new ArrayList<>();
        for (JsonObject row : api.listAll("alunos")) {
            records.add(JsonModels.aluno(row));
        }
        records.sort(Comparator.comparing(Aluno::getNome, String.CASE_INSENSITIVE_ORDER));
        return records;
    }

    public Aluno buscar(Long id) {
        JsonObject row = api.find("alunos", id);
        return row == null ? null : JsonModels.aluno(row);
    }

    public void salvar(Aluno entity) {
        Objects.requireNonNull(entity, "Registro é obrigatório.");
        JsonObject saved = api.save("alunos", entity.getId(), JsonModels.alunoPayload(entity));
        entity.setId(saved.get("id").getAsLong());
    }

    public void excluir(Long id) {
        api.delete("alunos", id);
    }
}
