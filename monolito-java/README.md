# Sistema de Matrículas — Monólito Java integrado à API

Esta pasta preserva a aplicação escolar em **Java 17, Servlets, JSP, CSS e Maven**. Alunos, cursos e matrículas fazem parte de um único projeto MVC, compilado em um único WAR e executado no Tomcat.

A persistência ocorre pela **API RESTful PHP** que está na raiz do repositório. Os DAOs Java são adaptadores HTTP; o Java não acessa o MySQL diretamente. O banco e as regras de integridade são compartilhados com todas as chamadas da API.

## Como executar

O caminho mais simples é iniciar toda a solução a partir da **raiz do repositório**, seguindo o [README principal](../README.md):

```bash
cp .env.example .env
# Configure as senhas no arquivo .env antes de iniciar.
docker compose up --build -d
```

No PowerShell, use `Copy-Item .env.example .env`.

Abra **http://localhost:8081/**. O Docker compila o WAR com Maven/JDK 17 e publica o artefato como `ROOT.war` no Tomcat 10.1. A API fica em `http://localhost:8080/`. O Java recebe `API_BASE_URL=http://api/api`, um endereço interno da rede Docker.

## Execução local no Tomcat

Pré-requisitos: JDK 17, Maven 3.9 ou superior, Tomcat 10.1 e API PHP em funcionamento.

1. Configure e inicie MySQL e API conforme o README principal. Importe apenas o schema central `database/schema.sql`, na raiz, para uma instalação nova.
2. Compile a partir da raiz do repositório:

   ```bash
   mvn -f monolito-java/pom.xml clean package
   ```

3. Defina no ambiente do Tomcat:

   ```bash
   export API_BASE_URL=http://127.0.0.1:8080/api
   ```

   No PowerShell:

   ```powershell
   $env:API_BASE_URL = "http://127.0.0.1:8080/api"
   ```

4. Configure o conector HTTP do Tomcat em `conf/server.xml` para a porta 8081, evitando conflito com a API na porta 8080.
5. Copie `monolito-java/target/sistema-matriculas.war` para `webapps` e inicie o Tomcat no ambiente configurado.
6. Acesse **http://localhost:8081/sistema-matriculas/**.

Se publicar como `ROOT.war`, a aplicação ficará em `http://localhost:8081/`. O endereço da API deve incluir o sufixo `/api`. Uma variável definida em um terminal separado não altera um Tomcat que já esteja executando como serviço.

Para trabalhar no VS Code, abra esta pasta com o suporte a Java e configure a publicação do WAR em uma instalação do Tomcat 10.1. O processo do servidor deve receber a mesma variável `API_BASE_URL`.

## Camadas

| Camada | Responsabilidade |
| --- | --- |
| Controller | Servlets recebem GET/POST, leem formulários e encaminham para JSP |
| Service | Coordena as operações usadas pelas telas |
| DAO | Converte entidades em chamadas HTTP para a API PHP |
| Cliente HTTP | Envia e recebe JSON e trata respostas e indisponibilidade da API |
| Model | Aluno, Curso, Matrícula e StatusMatricula |
| View | Formulários, listagens, página inicial e página de erro em JSP/CSS |

Os módulos continuam no mesmo WAR. A API PHP é um processo separado, chamado pelo servidor Java. A ausência de acesso JDBC elimina um segundo caminho de gravação no banco: cadastros feitos pelas telas passam pelas mesmas validações de CPF, e-mail, vínculos e vagas aplicadas ao Postman.

## Telas e operações

As rotas são relativas ao contexto de publicação da aplicação:

| Recurso | Listagem | Novo cadastro | Editar |
| --- | --- | --- | --- |
| Alunos | `/alunos` | `/alunos?acao=novo` | `/alunos?acao=editar&id=1` |
| Cursos | `/cursos` | `/cursos?acao=novo` | `/cursos?acao=editar&id=1` |
| Matrículas | `/matriculas` | `/matriculas?acao=novo` | `/matriculas?acao=editar&id=1` |

As telas enviam POST para salvar ou excluir. Os formulários incluem um token CSRF associado à sessão; exclusão por GET não é permitida. Após sucesso, o sistema redireciona para a listagem com HTTP 303, evitando reenviar o formulário ao atualizar a página.

As mensagens de erro da API são exibidas com escape HTML. Falhas de validação e conflitos preservam o status HTTP correspondente, como 422 e 409. Para excluir um aluno ou curso, primeiro exclua suas matrículas. Cancelar ou concluir uma matrícula preserva seu registro e deixa de ocupar uma vaga.

## Configuração e banco

O Java usa `API_BASE_URL`; não precisa de usuário ou senha do MySQL. O schema vigente está em [`../database/schema.sql`](../database/schema.sql). O banco original exige migração planejada caso contenha dados a reaproveitar: o schema atual destina-se a uma instalação nova e não transforma tabelas antigas automaticamente.

Sem configuração explícita, o cliente usa `http://localhost:8080/api`. O limite de conexão é 5 segundos e o limite de cada requisição é 15 segundos. Falhas de comunicação retornam 503; respostas malformadas da API retornam 502. Gravações não são repetidas automaticamente. Após uma falha de resposta, consulte a listagem antes de reenviar o cadastro, pois a API pode ter concluído a operação.

Veja os campos, os endpoints e todas as regras no [README principal](../README.md). A coleção [`../docs/postman_collection.json`](../docs/postman_collection.json) permite consultar os mesmos dados usados pelas telas.

## Testes

Na raiz do repositório, execute os testes Java:

```bash
mvn -f monolito-java/pom.xml test
```

Os testes do cliente HTTP usam um servidor local de teste e não exigem que MySQL ou a API PHP estejam ativos. Isso verifica o contrato do cliente; a execução completa abaixo verifica a comunicação com a aplicação PHP real.

Com o sistema completo ativo, execute os testes HTTP das telas e confira a persistência na API:

```bash
python3 tests/system_integration.py \
  --web-url http://127.0.0.1:8081 \
  --api-url http://127.0.0.1:8080
```

Se usar o WAR com o nome padrão, acrescente `/sistema-matriculas` à URL web. Veja os pré-requisitos e a cobertura em [`../tests/README.md`](../tests/README.md).

O projeto tem finalidade acadêmica e execução local. Não há autenticação ou autorização. A proteção CSRF dos formulários não substitui esses controles de acesso.
