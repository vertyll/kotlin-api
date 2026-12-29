# Architecture

## Packages

The code is split by feature, and each feature keeps its own controller, service, repository and model.

| Package       | Holds                                                                           |
|---------------|---------------------------------------------------------------------------------|
| `auth`        | sign-in, the session, token refresh and the identity read from Keycloak's token |
| `user`        | the local account mirrored from Keycloak                                        |
| `role`        | the roles the application knows (`USER`, `ADMIN`)                               |
| `translation` | the message catalog, its defaults and the admin endpoints that override them    |
| `config`      | security, CORS, OpenAPI and auditing                                            |
| `common`      | the base entity and the error handling                                          |

## Endpoints

The API is described by OpenAPI: the Swagger UI at `http://localhost:8080/swagger-ui.html` (local profile only)
lists every endpoint with its request and response.

Access is decided in two places: `SecurityConfig` admits the public paths and requires a signed-in user for the rest,
and `@PreAuthorize("hasRole('ADMIN')")` guards the admin endpoints.

The endpoints keep to one shape:

- The paths stand at the root, without a version or an `/api` prefix; the address the API is served at belongs to the
  deployment.
- Fields and parameters are in `snake_case`, which Jackson makes of the names in the code
  (`spring.jackson.property-naming-strategy`), and the constants of an enumeration in `UPPER_SNAKE_CASE`.
- A field the API does not know is refused with `400` rather than passed over
  (`spring.jackson.deserialization.fail-on-unknown-properties`), so a misspelled name is found at once.
- `OperationDescriptions` adds to the OpenAPI description of every endpoint the roles it asks for, taken from
  `@PreAuthorize`, and the problem document it refuses with. `uid` stands for anyone signed in, and
  `@SecurityRequirements` without a value asks for nothing. A refusal of the endpoint's own, such as `409`, is an
  `@ApiResponse` on its method; the ones anyone expects are its `default` response.
- A field or a parameter called `language` is given the format `bcp47` by `OperationDescriptions`.
- An answer of 2 KB or more is compressed (`server.compression`). Tomcat leaves out one whose `ETag` is strong, so the
  tag of the translations is weak, `W/"…"`.
- An identifier is a string in JSON, whatever the database keeps; a path whose identifier is no identifier answers
  `404`.
- A list is an object with `items` (`ListResponseDto`), so a page can be added without breaking a client.

A role may gain a value without the API being broken, so the description lists the values as
`examples` after the words "Extensible enum.", not as a closed `enum`: a client has a default for one it does not
know. `OpenEnumerations` does it, for the types `OpenApiConfig` names.

`KotlinApiApplicationTests` writes the description to `build/openapi/openapi.json`, and CI lints it with Spectral by
the rules in `config/spectral/ruleset.yaml`, most of which follow the Zalando guidelines. By hand, after the tests:

```bash
npx --yes @stoplight/spectral-cli@6.17.1 lint build/openapi/openapi.json --ruleset config/spectral/ruleset.yaml --fail-severity warn
```

## Accounts mirror Keycloak

Keycloak owns the person: credentials, email, name and realm roles. The `user` table holds a copy keyed by the Keycloak
identifier, written by `UserService.sync` at every sign-in. Roles the application does not know are ignored, so a role
added in Keycloak for another purpose never reaches the database.

## Errors are message keys

Every refusal is an RFC 9457 problem document carrying a message key instead of a sentence: [Error
responses](mechanisms/error-responses.md).

## Translations

Every message is a key of a catalog an administrator can edit: [Translation catalog](mechanisms/translation-catalog.md).

## Database

PostgreSQL, migrated by Flyway (`src/main/resources/db/migration`); Hibernate only validates the schema
(`ddl-auto: validate`). Entities extend `BaseEntity`, whose JPA auditing records when and by whom a row was created and
last changed; a change made without a signed-in user is recorded as `SYSTEM`.
