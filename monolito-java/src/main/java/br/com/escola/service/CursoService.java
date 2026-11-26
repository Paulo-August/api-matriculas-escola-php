package br.com.escola.service;

import br.com.escola.dao.CursoDAO;
import br.com.escola.model.Curso;
import java.util.List;
import java.util.Objects;

/** Orquestra o monólito; regras de negócio e persistência pertencem à API PHP. */
public class CursoService {
    private final CursoDAO dao;

    public CursoService() {
        this(new CursoDAO());
    }

    public CursoService(CursoDAO dao) {
        this.dao = Objects.requireNonNull(dao);
    }

    public List<Curso> listar() {
        return dao.listar();
    }

    public Curso buscar(Long id) {
        return dao.buscar(id);
    }

    public void salvar(Curso entity) {
        dao.salvar(entity);
    }

    public void excluir(Long id) {
        dao.excluir(id);
    }
}
