# ServiceHub API

API Spring Boot com PostgreSQL para cadastro de clientes e prestadores, publicação de serviços, contratação e avaliações. O fluxo da bancada usa `/api/v1` com autenticação Bearer JWT.

## O que foi implementado

- Cadastro de clientes e prestadores, login com JWT, senhas com hash BCrypt e autorização por papel e vínculo com o recurso.
- Publicação de serviços pelo prestador e contratação pelo cliente. A ordem guarda o preço do serviço no momento da contratação.
- Fluxo de ordens de `PENDING` até `COMPLETED`, com cancelamento antes do início e avaliação pública após a conclusão.
- Respostas de erro em `application/problem+json`, CORS para a bancada em `http://localhost:5173` e documentação interativa via Swagger.
- API e PostgreSQL no Docker Compose, com migrações Flyway e volume persistente. O projeto sobe na porta 8090 sem exigir um arquivo `.env`.

## Resultado da bancada

A bancada oficial aprovou **15 de 15 passos** em 8 de dezembro de 2026, com a API e o PostgreSQL rodando via Docker Compose. Os **12 testes Maven** também passaram. O código avaliado está na tag `etapa-final`.

[Baixar o relatório original da bancada em PDF](docs/relatorio-bancada.pdf)

## Rodar para a bancada

Na raiz do repositório, com o Docker Desktop aberto:

```sh
docker compose up -d --build
```

A API responde em `http://localhost:8090/api/v1/info`. O Swagger fica em `http://localhost:8090/swagger-ui.html`. O Compose já fornece a configuração local do PostgreSQL e o Flyway aplica as migrações na inicialização. `docker compose down` encerra os containers e preserva o volume do banco.

Use a [bancada do professor](https://github.com/eduwinner/servicehub-api) em `http://localhost:5173` com a URL da API `http://localhost:8090`. O guia da bancada informa como registrar o nome, gerar o PDF e enviar ao AVA.

## Contrato da bancada

- `POST /api/v1/auth/register` cadastra `CLIENT` e `PROVIDER`. `POST /api/v1/auth/login` emite o JWT.
- `POST /api/v1/services` permite publicação por prestador. `POST /api/v1/service-requests` cria uma ordem `PENDING` e fixa o preço atual do serviço.
- `PATCH /api/v1/service-requests/{id}/status` aplica as transições da ordem. Após `COMPLETED`, o cliente pode avaliar em `POST /api/v1/service-requests/{id}/reviews`.
- `GET /api/v1/services/{id}/reviews` retorna as avaliações públicas paginadas. Respostas de erro da bancada usam `application/problem+json`.

## Banco externo e execução fora do Compose

Configure `DB_URL` em formato JDBC, `DB_USERNAME` e `DB_PASSWORD` no ambiente da API. Para um Web Service no Render, use `ServiceHubAPI` como diretório raiz, `./Dockerfile` como caminho do Dockerfile e `SERVER_PORT=10000`. Use o host interno quando a API e o banco estiverem na mesma região e workspace. Configure `JWT_SECRET` com pelo menos 32 bytes para manter a validade dos tokens entre reinicializações. Por padrão, a chave é gerada em memória a cada inicialização. `CORS_ALLOWED_ORIGINS` aceita uma lista de origens separadas por vírgula e inclui `http://localhost:5173` por padrão quando a variável é omitida.

Os testes Maven usam H2 em memória. Execute `mvn -f ServiceHubAPI/pom.xml test` na raiz, com Java 17 e Maven instalados.
