# Demo Task Tracker

Task Tracker on Java with:

- Spring Boot
- PostgreSQL
- Liquibase
- Telegram Bot

Project Java version:

- `jenv local 21`
- Gradle toolchain uses Java 21

## Planned commands

- `/start`
- `/help`
- `/add <task text>`
- `/list`
- `/pending`
- `/todo`
- `/done_list`
- `/done <id>`
- `/delete <id>`
- `/clear`
- `/clear_done`
- `/stats`

## Run

Primary run mode is Docker Compose.

1. Configure local environment file:

   Project reads settings from `.env.properties`.
   For Docker run, database host is `demo-postgres`.

2. Start the full stack:

   ```bash
   docker compose up --build
   ```

3. Stop the stack:

   ```bash
   docker compose down
   ```

## Persistence

PostgreSQL data is stored in a dedicated named Docker volume:

- `demo-postgres-data`

This volume is not deleted on container restart and is not removed by regular `docker compose down`.
It will be deleted only if you explicitly remove volumes, for example with `docker compose down -v`.

## Production deployment

The production deployment mode is Docker Compose on a server.

GitVerse workflow:

- `.gitverse/workflows/ci.yml` runs the Gradle build and tests manually.
- `.gitverse/workflows/deploy.yml` builds and pushes a Docker image with Kaniko, uploads `docker-compose.prod.yml` to the server, writes the production `.env`, and runs `docker compose up -d`.

Required GitVerse secrets:

- `REGISTRY_PASSWORD`
- `REGISTRY_LOGIN`
- `DEPLOY_HOST`
- `DEPLOY_USER`
- `DEPLOY_SSH_KEY`
- `DEPLOY_PATH`
- `DB_USERNAME`
- `DB_PASSWORD`
- `TELEGRAM_BOT_TOKEN`
- `TELEGRAM_BOT_USERNAME`
- `AI_MODEL_URL`
- `AI_MODEL_NAME`
- `AI_MODEL_API_KEY`
- `PROXY_SERVER`
- `PROXY_SERVER_PORT`
- `PROXY_UUID`
- `PROXY_TLS_SERVER_NAME`
- `PROXY_REALITY_PUBLIC_KEY`
- `PROXY_REALITY_SHORT_ID`
- `PROXY_GRPC_SERVICE_NAME`

Required GitVerse variables:

- none

Server prerequisites:

- Docker with Docker Compose plugin
- SSH access for `DEPLOY_USER`
- `DEPLOY_PATH` directory writable by `DEPLOY_USER`

## Bot UX

- Bot replies are in Russian
- Telegram keyboard buttons are enabled
- Commands stay in English
- Responses use friendly formatting and emoji

## Local run without Docker app container

If you want to run only PostgreSQL in Docker and the app from your terminal, change `DB_URL` in `.env.properties` to a host-accessible address first, then run:

```bash
./gradlew bootRun
```

## Notes

- The bot currently supports a single Telegram account storage model keyed by `chatId`.
- The project includes an initial Liquibase changelog for the `tasks` table.
