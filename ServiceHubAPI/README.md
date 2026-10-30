# ServiceHub API

ServiceHub API é uma API REST para gerenciamento de serviços, desenvolvida em Java com Spring Boot. O projeto tem como objetivo permitir o cadastro, consulta, atualização e exclusão de serviços, seguindo boas práticas de arquitetura e documentação.

## Tecnologias utilizadas

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data JPA
- PostgreSQL
- SpringDoc OpenAPI (Swagger UI)
- Lombok
- Maven

## Funcionalidades

- Cadastro de serviços
- Listagem de serviços
- Busca por ID
- Atualização de serviço
- Exclusão de serviço
- Documentação interativa via Swagger

## Estrutura principal

- `com.servicehub.api.controller` - Endpoints REST
- `com.servicehub.api.service` - Lógica de negócio
- `com.servicehub.api.repository` - Repositórios JPA
- `com.servicehub.api.model` - Entidades
- `com.servicehub.api.dto` - Objetos de entrada e saída
- `com.servicehub.api.exception` - Tratamento global de exceções

## Pré-requisitos

Antes de rodar o projeto, certifique-se de que você tenha instalado:

- Java 17+
- Maven
- PostgreSQL em execução

## Configuração do banco de dados

A aplicação lê a URL, o usuário e a senha do banco pelas variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. Ao executar localmente, configure essas variáveis para a instância PostgreSQL disponível.

## Rodando localmente

### Executando os testes

Execute `mvn test` dentro de `ServiceHubAPI`. Os testes de integração usam o perfil `test` e um banco H2 em memória, sem exigir uma instância PostgreSQL.

### Opção 1: via Maven

Na raiz do projeto, execute:

```bash
mvn spring-boot:run
```

A aplicação iniciará em:

```text
http://localhost:8080
```

### Opção 2: empacotar e executar

```bash
mvn clean package
java -jar target/ServiceHubAPI-0.0.1-SNAPSHOT.jar
```

### Opção 3: via Docker Compose

Copie `ServiceHubAPI/.env.example` para `ServiceHubAPI/.env` e configure uma senha forte e exclusiva em `DB_PASSWORD`. O arquivo `.env` local está ignorado pelo Git. Em seguida, a partir de `ServiceHubAPI`, execute:

```bash
docker compose up --build -d
```

O Compose sobe a API na porta `SERVER_PORT` (8080 por padrão) e o PostgreSQL 15 numa rede bridge interna, sem publicar a porta do banco no host. Os dados do PostgreSQL persistem no volume nomeado `postgres_data`. A API só inicia depois que a verificação de saúde do banco passar.

Para ver os logs:

```bash
docker compose logs -f
```

Para encerrar os containers sem apagar os dados:

```bash
docker compose down
```

## Documentação Swagger

Após iniciar a aplicação, acesse a documentação interativa no navegador:

```text
http://localhost:8080/swagger-ui.html
```

A API também expõe a documentação OpenAPI em:

```text
http://localhost:8080/v3/api-docs
```

## Segurança

A API usa HTTP Basic sem estado. As rotas `/api/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**` e `/graphql/**` são públicas; as demais exigem autenticação. Criar, atualizar e excluir serviços exige a role `ADMIN`. `SecurityConfig` disponibiliza BCrypt para armazenamento de senhas; o provedor de usuários e a atribuição de roles devem ser configurados para o ambiente de implantação.

## Endpoints principais

### Serviços

- `POST /api/servicos` - Cadastrar serviço
- `GET /api/servicos` - Listar serviços
- `GET /api/servicos/{id}` - Buscar serviço por ID
- `PUT /api/servicos/{id}` - Atualizar serviço
- `DELETE /api/servicos/{id}` - Excluir serviço

## Observações

- O projeto já está preparado para uso com arquitetura em camadas, DTOs e tratamento de exceções.
- As respostas HTTP seguem as boas práticas, retornando `201`, `200`, `204` e erro estruturado em `400` e `404`.
