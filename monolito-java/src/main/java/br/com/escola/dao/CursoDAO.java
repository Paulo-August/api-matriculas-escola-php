package br.com.escola.dao;

import br.com.escola.model.Curso;
import br.com.escola.util.ApiClient;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Adaptador de persistência: o monólito acessa cursos pela API REST. */
public class CursoDAO {
    private final ApiClient api;

    public CursoDAO() {
        this(new ApiClient());
    }

    public CursoDAO(ApiClient api) {
        this.api = Objects.requireNonNull(api);
    }

    public List<Curso> listar() {
        List<Curso> records = new ArrayList<>();
        for (JsonObject row : api.listAll("cursos")) {
            records.add(JsonModels.curso(row));
        }
        records.sort(Comparator.comparing(Curso::getNome, String.CASE_INSENSITIVE_ORDER));
        return records;
    }

    public Curso buscar(Long id) {
        JsonObject row = api.find("cursos", id);
        return row == null ? null : JsonModels.curso(row);
    }

    public void salvar(Curso entity) {
        Objects.requireNonNull(entity, "Registro é obrigatório.");
        JsonObject saved = api.save("cursos", entity.getId(), JsonModels.cursoPayload(entity));
        entity.setId(saved.get("id").getAsLong());
    }

    public void excluir(Long id) {
        api.delete("cursos", id);
    }
}
