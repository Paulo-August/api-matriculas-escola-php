# Testes da API e do sistema integrado

## API PHP

Pré-requisitos: API em execução com seu schema aplicado em um banco MySQL
exclusivo para testes e Python 3.9 ou superior. Não há dependências Python externas.

```bash
python3 tests/integration.py --base-url http://127.0.0.1:8080
```

O comando retorna código `0` se todos os testes passarem; qualquer falha retorna
um código diferente de zero. Para executar somente um cenário:

```bash
python3 tests/integration.py --base-url http://127.0.0.1:8080 ApiTests.test_vacancy_cancellation_reactivation
```

Os 22 testes verificam CRUD das três entidades, paginação, respostas HTTP,
validação de JSON e tipos, CPF, unicidade, exclusão de registros vinculados,
vagas, cancelamento, reativação, transferência, entidades inativas, redução
de capacidade e rollback após conflitos. O cenário concorrente envia quatro
requisições simultâneas para uma única vaga e exige uma criação e três conflitos.

Cada teste usa dados fictícios com identificadores aleatórios e, ao terminar,
remove apenas os registros que criou, primeiro as matrículas e depois seus
alunos/cursos. A limpeza também roda após falhas de asserção. Uma interrupção
forçada do processo ou indisponibilidade da API pode deixar fixtures no banco;
por isso use um banco de testes, nunca um banco com dados reais.

Para exercitar concorrência real, use Apache/PHP-FPM ou o servidor PHP no Linux
com `PHP_CLI_SERVER_WORKERS=4`. Um servidor de um único processo serializa
requisições, de modo que o teste continua útil, mas não comprova a disputa
simultânea de locks. No Docker, a API usa Apache, com múltiplos processos.

Os testes não apagam o schema nem fazem `TRUNCATE` nas tabelas.

## Java + API PHP + MySQL

Inicie os três serviços e execute, na raiz do projeto:

```bash
python3 tests/system_integration.py --web-url http://127.0.0.1:8081 --api-url http://127.0.0.1:8080
```

Esta suíte usa Python 3.9 ou superior, sem bibliotecas externas. Os nove testes
acessam os formulários HTML reais do Java, mantêm cookies de sessão e extraem
os tokens CSRF antes de enviar os cadastros. Em seguida, consultam a API PHP
para conferir que as alterações foram persistidas pelo mesmo caminho usado
pelo monólito.

A cobertura inclui criação, edição e exclusão das três entidades pela interface;
erros de duplicidade, falta de vagas e registros vinculados apresentados pelo
Java; rejeição de exclusão via GET; rejeição de POST sem token, com token
inválido ou de outra sessão; e escape de conteúdo informado pelo usuário no HTML.

Os dados de teste são fictícios. Ao final de cada caso, a suíte tenta limpar
somente os próprios registros pela API, mesmo quando o fluxo Java falha. Essa
limpeza de contingência não substitui os testes explícitos de exclusão pelo
Java. Use um banco exclusivo de testes. A API e o monólito precisam apontar
para o mesmo conjunto de dados.

Para executar um caso isolado:

```bash
python3 tests/system_integration.py --web-url http://127.0.0.1:8081 --api-url http://127.0.0.1:8080 SystemTests.test_student_create_edit_delete_visible_in_api
```

Os testes unitários do cliente HTTP Java são executados separadamente:

```bash
cd monolito-java
mvn test
```
