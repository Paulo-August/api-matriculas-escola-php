package br.com.escola.service;

import br.com.escola.dao.MatriculaDAO;
import br.com.escola.model.Matricula;
import java.util.List;
import java.util.Objects;

/** Orquestra o monólito; regras de negócio e persistência pertencem à API PHP. */
public class MatriculaService {
    private final MatriculaDAO dao;

    public MatriculaService() {
        this(new MatriculaDAO());
    }

    public MatriculaService(MatriculaDAO dao) {
        this.dao = Objects.requireNonNull(dao);
    }

    public List<Matricula> listar() {
        return dao.listar();
    }

    public Matricula buscar(Long id) {
        return dao.buscar(id);
    }

    public void salvar(Matricula entity) {
        dao.salvar(entity);
    }

    public void excluir(Long id) {
        dao.excluir(id);
    }
}
