# Contents

Every document in this repository, the module it belongs to, and what it covers. Terms are defined in
[GLOSSARY.md](GLOSSARY.md), and the specifications behind them are in [STANDARDS.md](STANDARDS.md).

## Start here

| Document                  | Module | Kind              | Covers                                                         |
|---------------------------|--------|-------------------|----------------------------------------------------------------|
| [kotlin-api](README.md)   | —      | repository README | What the repository is, its stack and where to start.          |
| [Glossary](GLOSSARY.md)   | —      | reference         | Every term the docs use, and where it is explained.            |
| [Standards](STANDARDS.md) | —      | reference         | The RFCs and specifications the code implements or depends on. |

## Overview

| Document                                       | Module | Kind     | Covers                                                      |
|------------------------------------------------|--------|----------|-------------------------------------------------------------|
| [Development Setup](docs/development-setup.md) | —      | overview | Running the infrastructure, the application and the checks. |
| [Architecture](docs/architecture.md)           | —      | overview | Packages, endpoints, accounts and the database.             |
| [Authentication](docs/authentication.md)       | —      | overview | Sign-in, token authorization and sign-out.                  |

## Mechanisms

| Document                                                      | Module | Kind      | Covers                                                                                                     |
|---------------------------------------------------------------|--------|-----------|------------------------------------------------------------------------------------------------------------|
| [Cross-site requests](docs/mechanisms/cross-site-requests.md) | —      | mechanism | Why a forged request from another site cannot act with the user's session.                                 |
| [Error responses](docs/mechanisms/error-responses.md)         | —      | mechanism | What the API answers when it refuses a request, and how a client turns that into text.                     |
| [Problems](docs/problems.md)                                  | —      | reference | Every kind of problem the API answers with, whose address is the `type` of its document.                   |
| [Token refresh](docs/mechanisms/token-refresh.md)             | —      | mechanism | How the session keeps a valid access token without signing the user out when requests race.                |
| [Translation catalog](docs/mechanisms/translation-catalog.md) | —      | mechanism | Where the text behind every message key comes from, and how an administrator's edits survive a deployment. |
