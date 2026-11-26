-- Schema for a NEW installation. Back up existing databases before importing.
-- Run with an account permitted to CREATE DATABASE and CREATE TABLE.
CREATE DATABASE IF NOT EXISTS escola_matriculas
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE escola_matriculas;

CREATE TABLE IF NOT EXISTS aluno (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nome VARCHAR(120) NOT NULL,
  cpf CHAR(11) NOT NULL,
  email VARCHAR(120) NOT NULL,
  telefone VARCHAR(20) NULL,
  data_nascimento DATE NOT NULL,
  ativo BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  CONSTRAINT uk_aluno_cpf UNIQUE (cpf),
  CONSTRAINT uk_aluno_email UNIQUE (email),
  CONSTRAINT ck_aluno_ativo CHECK (ativo IN (0, 1))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS curso (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nome VARCHAR(100) NOT NULL,
  descricao VARCHAR(500) NULL,
  carga_horaria INT UNSIGNED NOT NULL,
  vagas INT UNSIGNED NOT NULL,
  ativo BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  CONSTRAINT ck_curso_carga CHECK (carga_horaria BETWEEN 1 AND 100000),
  CONSTRAINT ck_curso_vagas CHECK (vagas <= 100000),
  CONSTRAINT ck_curso_ativo CHECK (ativo IN (0, 1))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS matricula (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  aluno_id INT UNSIGNED NOT NULL,
  curso_id INT UNSIGNED NOT NULL,
  data_matricula DATE NOT NULL,
  status ENUM('ATIVA', 'CONCLUIDA', 'CANCELADA') NOT NULL DEFAULT 'ATIVA',
  observacao VARCHAR(500) NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_matricula_aluno_curso UNIQUE (aluno_id, curso_id),
  KEY ix_matricula_curso_status (curso_id, status),
  CONSTRAINT fk_matricula_aluno FOREIGN KEY (aluno_id)
    REFERENCES aluno (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_matricula_curso FOREIGN KEY (curso_id)
    REFERENCES curso (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;
