# Development Setup

## Prerequisites

- Docker or Podman, with Compose
- JDK 25

## Start the infrastructure

```bash
docker compose -f docker-compose.local.yml up -d
```

Every `docker compose` command here works verbatim as `podman compose`.

| Service      | Address                                     | Purpose                                         |
|--------------|---------------------------------------------|-------------------------------------------------|
| PostgreSQL   | `localhost:5432` (`postgres` / `postgres`)  | the `kotlin_api` database                       |
| Redis        | `localhost:6379`                            | sessions and the shared refresh lock            |
| Keycloak     | `http://localhost:9000` (`admin` / `admin`) | realm `kotlin-api`, imported on start           |
| MailDev      | `http://localhost:1080`                     | catches Keycloak's verification and reset mails |
| RedisInsight | `http://localhost:5540`                     | browsing the sessions in Redis                  |

Keycloak imports `keycloak/realm-export.json` on its first start, with two accounts:

| Account                  | Password           | Roles           |
|--------------------------|--------------------|-----------------|
| `admin@kotlin-api.local` | `kotlin-api-local` | `USER`, `ADMIN` |
| `user@kotlin-api.local`  | `kotlin-api-local` | `USER`          |

> [!NOTE]
>
> The realm lives in the `keycloak-data` volume afterwards, so a change to the export file only takes effect after
> `docker compose -f docker-compose.local.yml down -v`.

## Run the application

```bash
./gradlew bootRun
```

The `local` profile is the default, and `application-local.yml` already points at the containers above: there is
nothing to configure and no `.env` to create. Flyway migrates the database on start, and the translation catalog is
filled from `src/main/resources/i18n`.

The Swagger UI is at `http://localhost:8080/api/v1/swagger-ui.html` (local profile only). Open
`http://localhost:8080/api/v1/auth/authorize` to sign in; Keycloak returns you to the Swagger UI.

Signing in through the browser leaves a session cookie, so Swagger's "Try it out" calls run as the signed-in user, and
send the CSRF token in `X-XSRF-TOKEN` with every write ([Cross-site requests](mechanisms/cross-site-requests.md)).

## Checks

```bash
./gradlew check -x test   # ktlint and Detekt
./gradlew ktlintFormat    # fix formatting
./gradlew test            # unit and integration tests
```

The integration tests start PostgreSQL and Redis with Testcontainers, so Docker or Podman must be running. CI runs the
same two commands, then the Sonar analysis and the image build. `TestcontainersConfiguration` names the images, at the
tags `docker-compose.local.yml` pins; a version change updates both.

## Production

The image (`Dockerfile`) runs with the `prod` profile, which takes its settings from the environment:

| Variable                                                                | Purpose                                     |
|-------------------------------------------------------------------------|---------------------------------------------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`                                  | PostgreSQL                                  |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`                            | Redis; TLS unless `REDIS_SSL_ENABLED=false` |
| `KEYCLOAK_REALM_URL`, `KEYCLOAK_CLIENT_SECRET`                          | the realm and the confidential client       |
| `AUTH_CALLBACK_URL`, `AUTH_POST_LOGIN_URL`                              | where Keycloak returns and where it lands   |
| `FRONTEND_URL`                                                          | the only origin CORS admits                 |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP with STARTTLS                          |

Redis over TLS trusts the JVM's default certificate authorities. A cluster whose Redis presents a certificate from its
own internal authority needs that authority as an SSL bundle, `spring.data.redis.ssl.bundle`, with its truststore
mounted into the pod; the application is not deployed yet, so the profile names none.

## Documentation checks

The Markdown is formatted and linted with [markright](https://github.com/vertyll/markright), at the version the
[Docs workflow](../.github/workflows/docs.yml) pins. Install that version, from an archive of its
[release](https://github.com/vertyll/markright/releases) or with `cargo install --locked markright@VERSION`, then run:

```bash
markright fmt
markright check
```

`fmt` rewrites what it can; `check` reports the rest and fails on any issue, as the workflow does on every push and
pull request, and `check --fix` does both in one run. [`.markright.toml`](../.markright.toml) chooses the formatters
and linters and what each one skips.
