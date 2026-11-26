package br.com.escola.dao;

import br.com.escola.model.Aluno;
import br.com.escola.model.Curso;
import br.com.escola.model.Matricula;
import br.com.escola.model.StatusMatricula;
import com.google.gson.JsonObject;
import java.time.LocalDate;

/** Mapeamento explícito: snake_case no JSON, JavaBeans e LocalDate na aplicação. */
final class JsonModels {
    private JsonModels() {
    }

    static Aluno aluno(JsonObject row) {
        Aluno aluno = new Aluno();
        aluno.setId(row.get("id").getAsLong());
        aluno.setNome(row.get("nome").getAsString());
        aluno.setCpf(row.get("cpf").getAsString());
        aluno.setEmail(row.get("email").getAsString());
        aluno.setTelefone(nullableText(row, "telefone"));
        aluno.setDataNascimento(LocalDate.parse(row.get("data_nascimento").getAsString()));
        aluno.setAtivo(row.get("ativo").getAsBoolean());
        return aluno;
    }

    static Curso curso(JsonObject row) {
        Curso curso = new Curso();
        curso.setId(row.get("id").getAsLong());
        curso.setNome(row.get("nome").getAsString());
        curso.setDescricao(nullableText(row, "descricao"));
        curso.setCargaHoraria(row.get("carga_horaria").getAsInt());
        curso.setVagas(row.get("vagas").getAsInt());
        curso.setAtivo(row.get("ativo").getAsBoolean());
        return curso;
    }

    static Matricula matricula(JsonObject row, Aluno aluno, Curso curso) {
        Matricula matricula = new Matricula();
        matricula.setId(row.get("id").getAsLong());
        matricula.setAluno(aluno);
        matricula.setCurso(curso);
        matricula.setDataMatricula(LocalDate.parse(row.get("data_matricula").getAsString()));
        matricula.setStatus(StatusMatricula.valueOf(row.get("status").getAsString()));
        matricula.setObservacao(nullableText(row, "observacao"));
        return matricula;
    }

    static JsonObject alunoPayload(Aluno aluno) {
        JsonObject data = new JsonObject();
        data.addProperty("nome", aluno.getNome());
        data.addProperty("cpf", aluno.getCpf());
        data.addProperty("email", aluno.getEmail());
        data.addProperty("telefone", aluno.getTelefone());
        data.addProperty("data_nascimento", isoDate(aluno.getDataNascimento()));
        data.addProperty("ativo", aluno.isAtivo());
        return data;
    }

    static JsonObject cursoPayload(Curso curso) {
        JsonObject data = new JsonObject();
        data.addProperty("nome", curso.getNome());
        data.addProperty("descricao", curso.getDescricao());
        data.addProperty("carga_horaria", curso.getCargaHoraria());
        data.addProperty("vagas", curso.getVagas());
        data.addProperty("ativo", curso.isAtivo());
        return data;
    }

    static JsonObject matriculaPayload(Matricula matricula) {
        JsonObject data = new JsonObject();
        data.addProperty("aluno_id", matricula.getAluno() == null ? null : matricula.getAluno().getId());
        data.addProperty("curso_id", matricula.getCurso() == null ? null : matricula.getCurso().getId());
        data.addProperty("data_matricula", isoDate(matricula.getDataMatricula()));
        data.addProperty("status", matricula.getStatus() == null ? null : matricula.getStatus().name());
        data.addProperty("observacao", matricula.getObservacao());
        return data;
    }

    private static String nullableText(JsonObject row, String key) {
        return !row.has(key) || row.get(key).isJsonNull() ? null : row.get(key).getAsString();
    }

    private static String isoDate(LocalDate value) {
        return value == null ? null : value.toString();
    }
}
