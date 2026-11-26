# Sistema de Matrículas — Monólito Java e API RESTful PHP

O sistema escolar original em **Java 17, Servlets e JSP** foi preservado como aplicação web monolítica e integrado a uma **API RESTful em PHP com MySQL**. Os cadastros de alunos, cursos e matrículas continuam disponíveis pelas telas Java. Ao salvar ou consultar dados, o Java chama a API por HTTP; a API valida as regras e acessa o banco.

O repositório reúne duas aplicações executáveis: um único monólito Java para a interface e uma API PHP separada. Todos os módulos Java são compilados e publicados juntos em um arquivo WAR. A persistência fica centralizada em um único banco MySQL, acessado pela API.

Repositório: [Paulo-August/api-matriculas-escola-php](https://github.com/Paulo-August/api-matriculas-escola-php).

## Requisitos atendidos

| Requisito | Implementação |
| --- | --- |
| Preservar o sistema original | Interface Java/JSP, entidades, telas de alunos, cursos e matrículas |
| Manter o monólito Java | Uma aplicação MVC e um único WAR no Tomcat |
| Integrar com API RESTful PHP | Cliente HTTP Java e DAOs adaptadores consomem os endpoints PHP |
| PHP em camadas | Controller, Service, DAO e Model separados |
| MySQL | Um banco, com chaves estrangeiras e restrições de unicidade |
| CRUD completo | Alunos, cursos e matrículas pelas telas e pelos endpoints |
| Documentação | Este README, README do monólito e coleção Postman |

## Arquitetura da integração

```mermaid
flowchart TD
    navegador["Navegador: telas de cadastro"] --> java["Monólito Java: Controller, Service, JSP e DAO HTTP"]
    java --> api["API PHP: Controller, Service e DAO PDO"]
    api --> mysql[("MySQL: escola_matriculas")]
```

| Camada | Monólito Java | API PHP |
| --- | --- | --- |
| Controller | Servlets recebem os formulários e escolhem a página JSP | Recebe requisições HTTP e retorna status e JSON |
| Service | Coordena as operações das telas | Valida os dados e aplica as regras de negócio |
| DAO | Adaptadores convertem objetos Java em requisições HTTP | Executa SQL parametrizado usando PDO |
| Model | Aluno, Curso, Matrícula e status | Entidades e serialização dos dados |
| View | Páginas JSP e CSS | Representação JSON da resposta |

O Java não usa JDBC nem credenciais de MySQL nesta integração. Todas as operações persistentes passam pela API, inclusive exclusões. As regras de unicidade, disponibilidade de vagas e integridade dos vínculos são aplicadas pela API tanto para chamadas das telas quanto para chamadas do Postman. As operações de vagas usam transações e bloqueio de registros no banco.

## Executar o sistema completo com Docker

Pré-requisitos: Docker com o plugin Docker Compose e acesso para baixar as imagens e dependências de compilação.

1. Obtenha o projeto e entre na pasta:

   ```bash
   git clone https://github.com/Paulo-August/api-matriculas-escola-php.git
   cd api-matriculas-escola-php
   ```

2. Copie a configuração:

   ```bash
   cp .env.example .env
   ```

   No PowerShell, use `Copy-Item .env.example .env`.

3. Edite `.env` e defina as senhas de desenvolvimento em `DB_PASSWORD` e `DB_ROOT_PASSWORD`.
4. Compile e inicie os serviços:

   ```bash
   docker compose up --build -d
   ```

5. Abra o sistema Java em **http://localhost:8081/** e use os menus de Alunos, Cursos e Matrículas.
6. Confira a API e o banco:

   ```bash
   curl http://localhost:8080/health
   curl http://localhost:8080/health/ready
   ```

| Serviço | Endereço local padrão | Tecnologia |
| --- | --- | --- |
| Sistema web | `http://localhost:8081/` | Java 17 e Tomcat 10.1, WAR publicado como ROOT |
| API | `http://localhost:8080/` | PHP 8.4 e Apache |
| MySQL | Acesso interno dos contêineres | MySQL 8.4 |

A primeira compilação baixa dependências do Maven e pode demorar. Aguarde a inicialização dos serviços; acompanhe `docker compose logs -f` se necessário. O navegador acessa a aplicação Java, e o Java chama internamente `http://api/api`. O banco não publica sua porta no computador. As portas HTTP são publicadas apenas em `127.0.0.1`.

O schema SQL é aplicado automaticamente na primeira inicialização de um volume vazio. Reiniciar os contêineres preserva os dados. Para interromper os serviços sem apagar o banco, execute `docker compose down`.

## Executar sem Docker

### 1. Preparar a API e o banco

Pré-requisitos: PHP **8.2 ou superior**, extensões PDO e `pdo_mysql`, e MySQL **8.0 ou superior**. A API não depende de pacotes externos do Composer.

1. Copie `.env.example` para `.env`.
2. Para uma instalação nova, importe o schema na raiz do repositório:

   ```bash
   mysql -u root -p < database/schema.sql
   ```

3. Configure `.env` para a conexão local. Use `DB_HOST=127.0.0.1` e os dados de um usuário MySQL com acesso ao banco `escola_matriculas`.
4. Inicie a API na raiz do repositório:

   ```bash
   php -S 127.0.0.1:8080 -t public public/router.php
   ```

No Windows, execute os comandos em um terminal com PHP e MySQL disponíveis no `PATH`. Se usar XAMPP, confira a versão do PHP e as extensões. O servidor embutido do PHP é adequado para desenvolvimento.

### 2. Compilar e iniciar o monólito Java

Pré-requisitos: JDK **17**, Maven **3.9 ou superior** e Apache Tomcat **10.1**.

1. Compile o sistema a partir da raiz do repositório:

   ```bash
   mvn -f monolito-java/pom.xml clean package
   ```

2. Configure a variável de ambiente `API_BASE_URL` no processo que inicia o Tomcat:

   ```bash
   export API_BASE_URL=http://127.0.0.1:8080/api
   ```

   No PowerShell:

   ```powershell
   $env:API_BASE_URL = "http://127.0.0.1:8080/api"
   ```

3. Configure o conector HTTP do Tomcat para a porta **8081**, pois a API já utiliza 8080. Essa configuração fica em `conf/server.xml` da instalação do Tomcat.
4. Publique `monolito-java/target/sistema-matriculas.war` na pasta `webapps` e inicie o Tomcat no ambiente configurado.
5. Acesse **http://localhost:8081/sistema-matriculas/**.

Se publicar o mesmo artefato como `ROOT.war`, em uma instância preparada para essa aplicação raiz, o endereço será `http://localhost:8081/`, como no Docker. A variável deve estar disponível para o processo do Tomcat: defini-la apenas em um terminal separado não altera um serviço Tomcat que já esteja em execução.

Veja também [`monolito-java/README.md`](monolito-java/README.md).

### Configuração

| Variável | Finalidade |
| --- | --- |
| `APP_PORT` | Porta local da API no Docker; padrão `8080` |
| `WEB_PORT` | Porta local do sistema Java no Docker; padrão `8081` |
| `APP_TIMEZONE` | Fuso usado pela API nas regras de datas; `America/Sao_Paulo` |
| `API_BASE_URL` | Endereço da API visto pelo Java, incluindo `/api` |
| `DB_HOST` | Host do MySQL; na execução local normalmente `127.0.0.1` |
| `DB_PORT` | Porta do MySQL; normalmente `3306` |
| `DB_DATABASE` | Nome do banco; `escola_matriculas` |
| `DB_USERNAME` | Usuário da API no MySQL |
| `DB_PASSWORD` | Senha do usuário da API |
| `DB_ROOT_PASSWORD` | Senha de inicialização do MySQL no Docker |

No Docker, o Compose configura a API com `DB_HOST=db`, `DB_PORT=3306` e `DB_DATABASE=escola_matriculas`, e configura o Java com `API_BASE_URL=http://api/api`. Na execução local, configure as variáveis conforme a localização dos processos. O Java não precisa das variáveis `DB_*`.

O arquivo `.env` é ignorado pelo Git. Versione apenas `.env.example`, sem senhas reais. O diretório público do servidor PHP deve ser `public/`, para que configurações e arquivos internos não sejam expostos.

### Banco único e instalação existente

O arquivo [`database/schema.sql`](database/schema.sql), na raiz, é a definição de banco desta solução. Não é necessário criar um segundo banco para o Java.

O schema fornecido é destinado a uma instalação nova. Ele não constitui uma migração automática do banco do projeto Java original. Para reaproveitar dados antigos, planeje uma migração com cópia de segurança, adequação dos tipos e normalização dos CPFs antes de apontar a API para essa base. A simples importação sobre tabelas já existentes não faz essas conversões.

## Organização do repositório

| Caminho | Responsabilidade |
| --- | --- |
| `monolito-java/` | Aplicação Java MVC original integrada à API, Maven, JSP e Dockerfile do Tomcat |
| `monolito-java/src/main/java/` | Controllers, Services, Models, DAOs adaptadores e cliente HTTP Java |
| `monolito-java/src/main/webapp/` | Telas JSP e CSS |
| `public/` | Ponto de entrada HTTP da API PHP |
| `src/Controller/` | Controllers PHP |
| `src/Service/` | Validação e regras de negócio da API |
| `src/DAO/` | Consultas SQL e persistência PDO |
| `src/Model/` | Entidades PHP e serialização |
| `src/Validation/` | Validações reutilizáveis |
| `src/Exception/` | Erros controlados da API |
| `database/` | Schema MySQL central |
| `docs/` | Coleção Postman |
| `tests/` | Testes HTTP da API e da integração completa |
| `compose.yaml` | Inicialização conjunta do Java, PHP e MySQL |

### Entidades e relacionamentos

```mermaid
erDiagram
    ALUNO ||--o{ MATRICULA : possui
    CURSO ||--o{ MATRICULA : recebe
    ALUNO {
        int id PK
        string nome
        string cpf UK
        string email UK
        date data_nascimento
        boolean ativo
    }
    CURSO {
        int id PK
        string nome
        int carga_horaria
        int vagas
        boolean ativo
    }
    MATRICULA {
        int id PK
        int aluno_id FK
        int curso_id FK
        date data_matricula
        string status
    }
```

Uma matrícula pertence a um aluno e a um curso. O par `aluno_id` + `curso_id` é único, inclusive quando a matrícula está cancelada ou concluída. Para reativar uma matrícula, altere seu status.

## Usar as telas Java

As rotas abaixo são relativas à raiz do sistema web (`http://localhost:8081` no Docker). Se o WAR foi publicado com o nome `sistema-matriculas`, acrescente esse contexto antes das rotas.

| Tela | Listagem | Cadastro | Edição |
| --- | --- | --- | --- |
| Alunos | `/alunos` | `/alunos?acao=novo` | `/alunos?acao=editar&id=1` |
| Cursos | `/cursos` | `/cursos?acao=novo` | `/cursos?acao=editar&id=1` |
| Matrículas | `/matriculas` | `/matriculas?acao=novo` | `/matriculas?acao=editar&id=1` |

Use os formulários e botões de cada página. Salvamentos e exclusões são enviados por POST, com token CSRF de sessão. Após uma operação bem-sucedida, o sistema redireciona para a listagem com HTTP 303. Erros de validação ou conflito da API são apresentados pela aplicação Java com mensagens escapadas em HTML.

Os dados são compartilhados entre os dois acessos: um aluno criado pela tela pode ser consultado na API; um curso criado pela API aparece na listagem Java. A comunicação com a API acontece no servidor Java, portanto não depende de CORS no navegador.

O cliente Java tem limite de 5 segundos para conexão e 15 segundos por requisição. Falhas de comunicação geram uma mensagem de indisponibilidade, com HTTP 503; respostas inválidas da API geram 502. Gravações não são repetidas automaticamente. Se uma resposta se perder, consulte a listagem antes de tentar salvar novamente, pois a primeira chamada pode já ter sido concluída.

## Endpoints da API PHP

URL base de desenvolvimento: `http://localhost:8080`. As rotas usam nomes no plural. Envie `Content-Type: application/json` em POST, PUT e PATCH.

| Método | Rota | Operação | Sucesso |
| --- | --- | --- | --- |
| GET | `/` | Consultar informações da API | 200 |
| GET | `/health` | Verificar se a aplicação responde | 200 |
| GET | `/health/ready` | Verificar conexão e tabelas do banco | 200 |
| GET | `/api/alunos` | Listar alunos | 200 |
| GET | `/api/alunos/{id}` | Consultar aluno | 200 |
| POST | `/api/alunos` | Criar aluno | 201 |
| PUT | `/api/alunos/{id}` | Substituir dados do aluno | 200 |
| PATCH | `/api/alunos/{id}` | Atualizar campos do aluno | 200 |
| DELETE | `/api/alunos/{id}` | Excluir aluno sem matrículas | 204 |
| GET | `/api/cursos` | Listar cursos | 200 |
| GET | `/api/cursos/{id}` | Consultar curso | 200 |
| POST | `/api/cursos` | Criar curso | 201 |
| PUT | `/api/cursos/{id}` | Substituir dados do curso | 200 |
| PATCH | `/api/cursos/{id}` | Atualizar campos do curso | 200 |
| DELETE | `/api/cursos/{id}` | Excluir curso sem matrículas | 204 |
| GET | `/api/matriculas` | Listar matrículas | 200 |
| GET | `/api/matriculas/{id}` | Consultar matrícula | 200 |
| POST | `/api/matriculas` | Criar matrícula | 201 |
| PUT | `/api/matriculas/{id}` | Substituir dados da matrícula | 200 |
| PATCH | `/api/matriculas/{id}` | Atualizar campos da matrícula | 200 |
| DELETE | `/api/matriculas/{id}` | Excluir matrícula | 204 |

`{id}` deve ser um inteiro positivo. PUT exige os campos obrigatórios do recurso e restaura os opcionais omitidos aos valores padrão. PATCH permite enviar apenas os campos que devem mudar e exige pelo menos um campo. O ID é gerado pelo banco e não pode ser definido ou alterado pelo corpo da requisição.

As rotas também aceitam uma barra final. OPTIONS retorna 204 e o cabeçalho `Allow`; métodos não previstos, incluindo HEAD, retornam 405. A API não habilita CORS.

### Paginação

As listagens aceitam `page` e `per_page`:

```http
GET /api/alunos?page=1&per_page=20
```

A página começa em 1 e tem limite de 1.000.000. O tamanho padrão é 20, com limite de 100 registros por página. Envie inteiros positivos sem zeros à esquerda. Parâmetros de consulta desconhecidos são rejeitados.

```json
{
  "data": [],
  "meta": {
    "page": 1,
    "per_page": 20,
    "total": 0,
    "total_pages": 0
  }
}
```

### Campos

| Recurso | Campo | Tipo JSON / formato |
| --- | --- | --- |
| Aluno | `nome` | obrigatório; string de 2 a 120 caracteres |
| Aluno | `cpf` | obrigatório; string com dígitos verificadores válidos, com ou sem pontuação |
| Aluno | `email` | obrigatório; e-mail válido com até 120 caracteres; normalizado para minúsculas |
| Aluno | `telefone` | opcional; string de até 20 caracteres ou `null`; padrão `null` |
| Aluno | `data_nascimento` | obrigatório; string `AAAA-MM-DD`, sem data futura |
| Aluno | `ativo` | opcional; boolean (`true` ou `false`); padrão `true` |
| Curso | `nome` | obrigatório; string de 2 a 100 caracteres |
| Curso | `descricao` | opcional; string de até 500 caracteres ou `null`; padrão `null` |
| Curso | `carga_horaria` | obrigatório; inteiro de 1 a 100.000 |
| Curso | `vagas` | obrigatório; inteiro de 0 a 100.000 |
| Curso | `ativo` | opcional; boolean; padrão `true` |
| Matrícula | `aluno_id` | obrigatório; inteiro positivo de até 4.294.967.295 |
| Matrícula | `curso_id` | obrigatório; inteiro positivo de até 4.294.967.295 |
| Matrícula | `data_matricula` | opcional; string `AAAA-MM-DD`, sem data futura; padrão data atual |
| Matrícula | `status` | opcional; `ATIVA`, `CONCLUIDA` ou `CANCELADA`; padrão `ATIVA` |
| Matrícula | `observacao` | opcional; string de até 500 caracteres ou `null`; padrão `null` |

Campos desconhecidos são rejeitados. Números e booleanos devem ser enviados com seus tipos JSON, por exemplo `"vagas": 20` e `"ativo": true`, sem aspas nos valores. As datas são validadas como datas reais entre `1000-01-01` e a data atual. O CPF é armazenado somente com dígitos. As regras de obrigatoriedade se aplicam a POST e PUT; no PATCH, apenas os campos enviados são validados.

## Exemplos de chamadas diretas à API

Execute os exemplos no Bash. No PowerShell, prefira `curl.exe` para evitar o alias `curl`; para enviar JSON, também é possível usar o Postman ou `Invoke-RestMethod`.

### 1. Criar aluno

```bash
curl -i -X POST http://localhost:8080/api/alunos \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Ana Souza","cpf":"529.982.247-25","email":"ana.exemplo@example.com","telefone":"34999990000","data_nascimento":"2004-05-20","ativo":true}'
```

Uma criação bem-sucedida retorna HTTP **201**, o recurso em `data` e o cabeçalho `Location` com seu endereço. Guarde o `id` retornado.

### 2. Criar curso

```bash
curl -i -X POST http://localhost:8080/api/cursos \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Programação PHP","descricao":"Fundamentos de APIs REST","carga_horaria":40,"vagas":25,"ativo":true}'
```

### 3. Matricular aluno

Substitua os IDs pelos retornados nas duas criações:

```bash
curl -i -X POST http://localhost:8080/api/matriculas \
  -H 'Content-Type: application/json' \
  -d '{"aluno_id":1,"curso_id":1,"data_matricula":"2026-11-26","status":"ATIVA","observacao":"Matrícula feita pela API"}'
```

### 4. Consultar e atualizar

```bash
curl http://localhost:8080/api/matriculas/1

curl -i -X PATCH http://localhost:8080/api/matriculas/1 \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONCLUIDA"}'
```

Para atualizar todos os dados de um curso com PUT:

```bash
curl -i -X PUT http://localhost:8080/api/cursos/1 \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Programação PHP e MySQL","descricao":"APIs e persistência","carga_horaria":60,"vagas":25,"ativo":true}'
```

### 5. Excluir

Exclua a matrícula antes de excluir o aluno ou o curso vinculados:

```bash
curl -i -X DELETE http://localhost:8080/api/matriculas/1
curl -i -X DELETE http://localhost:8080/api/cursos/1
curl -i -X DELETE http://localhost:8080/api/alunos/1
```

DELETE bem-sucedido retorna **204**, sem corpo. Cancelar uma matrícula pelo PATCH preserva o histórico; DELETE remove o registro.

## Regras de negócio e erros

- CPF e e-mail de aluno são únicos.
- Matrículas ativas exigem aluno e curso ativos.
- Desativar aluno ou curso preserva as matrículas existentes. Uma operação posterior de criação ou atualização de matrícula com status `ATIVA` exige que ambos estejam ativos.
- Apenas matrículas com status `ATIVA` ocupam vagas.
- A criação, transferência e reativação de matrículas respeitam a capacidade do curso.
- Não é permitido reduzir as vagas abaixo da quantidade de matrículas ativas.
- Alunos e cursos com matrículas vinculadas não podem ser excluídos, independentemente do status dessas matrículas.
- Não é permitido cadastrar uma segunda matrícula para o mesmo aluno no mesmo curso.

Erros são retornados em JSON, com uma estrutura consistente:

```json
{
  "error": {
    "code": "validation_error",
    "message": "Dados inválidos.",
    "details": {
      "cpf": "CPF inválido."
    }
  }
}
```

O exemplo demonstra o formato; código, mensagem e detalhes específicos dependem da falha.

| HTTP | Significado |
| --- | --- |
| 400 | Requisição malformada, como JSON inválido |
| 404 | Rota ou registro não encontrado |
| 405 | Método não permitido para a rota |
| 409 | Conflito, como duplicidade, falta de vagas ou exclusão de registro vinculado |
| 413 | Corpo da requisição maior que 1 MiB |
| 415 | Corpo enviado sem tipo de conteúdo JSON aceito |
| 422 | Campos ou valores inválidos |
| 500 | Falha interna inesperada |
| 503 | Banco indisponível ou schema não inicializado na verificação de prontidão |

O corpo deve ser um objeto JSON; corpo vazio, JSON inválido ou outro tipo JSON retornam 400. Consultas usam prepared statements. Falhas internas não devem expor SQL, senhas ou stack traces nas respostas. O Docker publica a aplicação apenas no endereço local `127.0.0.1` e não publica a porta do banco no host.

## Postman e testes

Importe [`docs/postman_collection.json`](docs/postman_collection.json) no Postman e ajuste a variável `base_url` se necessário. A coleção tem requisições para todos os endpoints, captura os IDs após as criações e pode ser executada na ordem apresentada. Os últimos passos excluem os registros criados.

Para executar os testes HTTP da API, deixe a API e o banco ativos e utilize Python 3.9 ou superior:

```bash
python3 tests/integration.py --base-url http://127.0.0.1:8080
```

Para verificar o fluxo completo pelas telas Java e a persistência visível na API, deixe os três serviços ativos:

```bash
python3 tests/system_integration.py \
  --web-url http://127.0.0.1:8081 \
  --api-url http://127.0.0.1:8080
```

Se o WAR estiver publicado sob um contexto, use, por exemplo, `--web-url http://127.0.0.1:8081/sistema-matriculas`.

Os testes Java podem ser executados separadamente, na raiz do repositório:

```bash
mvn -f monolito-java/pom.xml test
```

No Windows, o comando Python pode ser `python` ou `py -3`. As suítes HTTP usam apenas a biblioteca padrão do Python, criam seus próprios registros e tentam removê-los ao finalizar. Utilize um banco exclusivo de desenvolvimento/testes. Os comandos acima são instruções de execução; veja [`tests/README.md`](tests/README.md) para cobertura, pré-requisitos e limitações de validação.

O workflow do GitHub Actions inclui testes Java e uma execução da solução com Docker Compose para verificar a integração sobre Apache, Tomcat e MySQL. Consulte a aba [Actions](https://github.com/Paulo-August/api-matriculas-escola-php/actions) para o resultado de cada execução; a existência do workflow não significa que uma execução específica já tenha passado.

## Atualizar o repositório no GitHub

Após clonar o [repositório público](https://github.com/Paulo-August/api-matriculas-escola-php), o remoto `origin` já estará configurado. Para enviar alterações autorizadas:

```bash
git status
git add .
git commit -m "Atualiza sistema de matrículas"
git push origin main
```

Confira `git status` antes do envio para garantir que `.env`, dados locais e credenciais não sejam incluídos. Para uma cópia em outra conta, crie um fork e ajuste o remoto conforme o seu fluxo de colaboração.

## Roteiro de apresentação

1. Mostrar o monólito Java, a API PHP em camadas e o banco MySQL único.
2. Criar aluno, curso e matrícula pelas telas Java.
3. Consultar os mesmos registros nos endpoints da API pelo Postman.
4. Alterar um registro pela API e atualizar a tela para ver a mudança.
5. Demonstrar uma validação, uma duplicidade e o bloqueio por falta de vagas.
6. Excluir os registros pelas telas, começando pela matrícula, e verificar a API.
7. Mostrar os testes, a documentação e o repositório no GitHub.

O escopo é acadêmico e local. O sistema não implementa autenticação ou autorização; em uma implantação com acesso externo, essas funcionalidades, HTTPS e controles de acesso aos dados dos alunos precisam ser acrescentados.
