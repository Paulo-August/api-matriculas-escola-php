package br.com.escola.model; import static org.junit.jupiter.api.Assertions.*; import org.junit.jupiter.api.Test;
class AlunoTest { @Test void deveManterDados(){Aluno a=new Aluno();a.setNome("Maria Silva");a.setAtivo(true);assertEquals("Maria Silva",a.getNome());assertTrue(a.isAtivo());} }
