package br.com.escola.service;

import br.com.escola.dao.AlunoDAO;
import br.com.escola.model.Aluno;
import java.util.List;
import java.util.Objects;

/** Orquestra o monólito; regras de negócio e persistência pertencem à API PHP. */
public class AlunoService {
    private final AlunoDAO dao;

    public AlunoService() {
        this(new AlunoDAO());
    }

    public AlunoService(AlunoDAO dao) {
        this.dao = Objects.requireNonNull(dao);
    }

    public List<Aluno> listar() {
        return dao.listar();
    }

    public Aluno buscar(Long id) {
        return dao.buscar(id);
    }

    public void salvar(Aluno entity) {
        dao.salvar(entity);
    }

    public void excluir(Long id) {
        dao.excluir(id);
    }
}
