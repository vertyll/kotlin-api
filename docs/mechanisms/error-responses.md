# Error responses

What the API answers when it refuses a request, and how a client turns that into text.

Every refusal is an RFC 9457 problem document (`application/problem+json`, built by `Problems` and
`GlobalExceptionHandler`). The server never sends prose a person reads:

| Field    | Holds                                                                                                                              |
|----------|------------------------------------------------------------------------------------------------------------------------------------|
| `type`   | the address of what the kind of problem means, in [Problems](../problems.md); `about:blank`, or none, where the status says it all |
| `title`  | the name of that kind, or of the status                                                                                            |
| `status` | the HTTP status                                                                                                                    |
| `code`   | a key of the translation catalog, e.g. `errors.user.notFound`                                                                      |
| `args`   | the ICU arguments for that key; in a validation error, keyed by field                                                              |
| `errors` | in a validation error, the message keys of each invalid field                                                                      |

A refusal of the security filter chain, which no controller sees, is the same document: `401` with
`errors.auth.authenticationRequired` and `403` with `errors.auth.accessDenied` (`ProblemSecurityHandlers`). They also
carry the challenge RFC 6750 asks for, `WWW-Authenticate: Bearer`, with `error="invalid_token"` when a token was sent
and refused and `error="insufficient_scope"` when a valid token lacks the permission.

The client translates: it loads the catalog once from `GET /translations/{language}` and formats `code` with `args`
as an ICU MessageFormat message, in its reader's language. A new error is therefore a new key in
`src/main/resources/i18n/en.json` and `pl.json`, never a sentence in the code.

## The id of a request

Every response, a refusal included, returns the id its request was followed by in `X-Flow-ID`, and every line logged for
the request has it, so whoever reports a fault can say which request it was. The id is the one the caller sent, if it is
1 to 128 letters, digits and `/`, `+`, `_`, `-` or `=`, and a new UUID otherwise. `FlowIdFilter` takes it before
every other filter, and `logging.pattern.correlation` prints it before the name of the logger.
