# my.skadisquad.com

Applications for **SkadiSquad**, an arctic winter training. The app
replaces the application form of the website skadisquad.com: applicants
create an account, write their application over time, submit it, follow
its status and can delete their account and data. The team reviews the
applications.

This repository is the companion code of the article series
**"Passwordless Vaadin: From Passkeys to Hardware Keys"**. Each part of
the series has its own tag. This state is the starting point of part 1:
a classic **password login** (jCustos). Passkeys and hardware keys
(WebAuthn, hand-built on webauthn4j) follow in later parts.

## Stack

| Concern | Choice |
|---|---|
| UI | Vaadin Flow 25.4 (`vaadin-core`), Lumo with the SkadiSquad theme |
| Runtime | Java 26, Jetty 12.1 (WAR on `jetty:run`, or embedded fat jar) |
| Security frame | jCustos: password login, sessions, roles, audit log |
| Persistence | Eclipse Store, local data directory (users, sessions, audit, applications) |
| Tests | JUnit + Vaadin Browserless (no mocks), PIT mutation testing |

## Roles and views

| Route | View | Visible for |
|---|---|---|
| `/` | Start page: hero, "Bewerbung beginnen", three steps | everyone |
| `/login` | Login with e-mail and password | everyone |
| `/register` | Create an applicant account | everyone |
| `/my-application` | Own application: status, form, submit/withdraw, delete account | `APPLICANT` |
| `/team` | Submitted applications: filter, detail, review, decision | `TEAM` |
| `/setup` | First-admin bootstrap | until the first admin exists |
| `/audit`, `/admin/sessions`, `/admin/roles` | Administration | `ADMIN` |

Applicants register themselves and get the role `APPLICANT` only. The
bootstrap administrator gets `ADMIN` and `TEAM`; further team members are
granted `TEAM` in the role administration.

Account ids are random positive 63-bit numbers, not a sequence: the id of a
deleted account is not handed to the next registration.

Passwords need at least 15 characters everywhere (registration, setup,
"create user" in the administration), as NIST SP 800-63B-4 asks for
passwords that are the only authentication factor.

"Sign out" ends the session completely: the session record in the jCustos
store is marked revoked, the HTTP session is invalidated and the Vaadin
session closed, so the old session cookie leads back to `/login`. The same
logout service is registered with jCustos at bootstrap. The login opens in
the language chosen before (`/login?lang=en`).

Session records are stored under a reference to the session
(`sref-…`, part of a SHA-256), never under the session id itself: that id is
the session cookie. Records an earlier version stored under raw session ids
are removed at start.

All Argon2id pipelines (login, registration, setup, "create user") share one
limiter: at most three password derivations of about 80 MiB run at a time,
a further one waits up to 250 ms and is then refused. That fits a 512 MiB
heap.

### Application life cycle

`DRAFT` → `SUBMITTED` → `IN_REVIEW` → `ACCEPTED` / `REJECTED`.
Every change of a draft is saved immediately. Submitting requires all
required answers and the consent to the privacy notice. Until the team
decides, the applicant may withdraw — the application becomes a draft
again. The team never sees drafts. Voluntary health data is only stored
with the applicant's explicit consent (Art. 9 GDPR) and is only visible in
the team area. "Konto und Daten löschen" removes application, account and
stored sessions.

## Data

All data lives in the local data directory (default `./data`, git-ignored):

| Directory | Content |
|---|---|
| `jcustos-store/` | jCustos framework store: audit events, sessions, versions |
| `app-store/` | application store: user directory and applications |
| `jcustos/bootstrap.token` | one-time token for `/setup` |

Nothing is sent to other servers, with one exception: the password check
at registration asks the Have-I-Been-Pwned range API with the first five
hex characters of the password's SHA-1 hash (k-anonymity). Disable it with
`-Dapp.hibp.enabled=false`.

## Quick start (development)

```bash
./mvnw                              # default goal = jetty:run on :8080
```

The first start prints a one-time bootstrap token to the log and writes it
to `./data/jcustos/bootstrap.token`. Open `http://localhost:8080/login` —
you are redirected to `/setup` until you have used the token to create the
first administrator.

## Build

```bash
./mvnw clean verify                                 # compile, tests, SpotBugs (~11 min: hash calibration)
./mvnw -Pproduction package                         # production WAR
./mvnw -P production,_shadejar -DskipTests package  # self-contained fat jar target/application.jar
./mvnw -P_mutation-gate \
       org.pitest:pitest-maven:mutationCoverage \
       verify                                       # PIT + enforce coverage floors
```

The frontend build needs Node.js 26; if an older version is installed,
Vaadin downloads Node.js 26 into `~/.vaadin`. On slim Linux images the
Node.js 26 binaries also need the `libatomic1` package.

The app runs with Vaadin's strict Content Security Policy in `warn` mode by
default (fat jar and WAR): Vaadin sends a `Content-Security-Policy-Report-Only`
header and logs every server-side call that would break under the strict
policy. `-Dvaadin.contentSecurityPolicy=strict` enforces it, `off` sends none.

## Running the fat jar

```bash
java -jar target/application.jar
```

Every setting is a system property or, alternatively, an environment
variable:

| System property | Environment | Default | Meaning |
|---|---|---|---|
| `app.host` | `APP_HOST` | `127.0.0.1` | bind address |
| `app.port` | `APP_PORT` | `8080` | HTTP port |
| `app.forwarded` | `APP_FORWARDED` | `false` | trust `Forwarded` / `X-Forwarded-*` headers of a reverse proxy |
| `app.storage.dir` | `APP_STORAGE_DIR` | `./data` | data directory |
| `app.default.locale` | `APP_DEFAULT_LOCALE` | `de` | default UI language (`de` or `en`) |
| `app.hibp.enabled` | – | `true` | Have-I-Been-Pwned check at registration |
| `vaadin.contentSecurityPolicy` | `APP_CONTENT_SECURITY_POLICY` | `warn` | CSP mode: `warn` (report-only), `strict` (enforced), `off` |
| `app.trial.banner` | `APP_TRIAL_BANNER` | `true` | trial-operation notice on start page, registration and applicant area |

Example behind a TLS-terminating reverse proxy on the same host:

```bash
APP_HOST=127.0.0.1 APP_PORT=8090 APP_FORWARDED=true \
APP_STORAGE_DIR=/path/to/data \
java -jar application.jar
```

or with system properties:

```bash
java -Dapp.host=127.0.0.1 -Dapp.port=8090 -Dapp.forwarded=true \
     -Dapp.storage.dir=/path/to/data -jar application.jar
```

With `app.forwarded=true` the app takes client address and scheme from the
proxy headers; the session cookie `SKADIMY_SESSION` (always `HttpOnly`)
then also carries `Secure` when the proxy forwards `X-Forwarded-Proto:
https`. Only enable it when the app is reachable through the proxy alone
(bind to `127.0.0.1`).

## Languages

German is the default (the website addresses visitors with "Du"); English
is the second language, switchable in the header ("DE · EN", or `?lang=en`).
All texts are in `src/main/resources/vaadin-i18n/translations*.properties`.

## Architecture at a glance

```
src/main/java/com/skadisquad/my/
├── Application.java             ← embedded Jetty launcher (fat jar)
├── AppShell.java                ← @Push, theme, viewport
├── AppServlet.java              ← VaadinServlet
├── SessionCookieConfigurer.java ← session cookie name SKADIMY_SESSION
├── domain/                      ← Application, sections (value objects), status, options
├── service/                     ← ApplicationService, RegistrationService, AccountService, repositories
├── i18n/                        ← I18n.tr facade, AppI18NProvider, AppLocales
├── security/
│   ├── bootstrap/               ← jCustos wiring, storage pair
│   ├── model/                   ← AppUser, persistent user directory
│   ├── roles/                   ← ADMIN / TEAM / APPLICANT, @VisibleFor
│   ├── storage/                 ← AppStoragePaths, AppDataRoot (Eclipse Store root)
│   └── services/                ← authentication, authorization, password preflight
└── views/
    ├── ui/                      ← design building blocks (Sq, AuthShell, LocaleSwitcher)
    ├── application/             ← application form, status steps, summary
    ├── MainLayout.java          ← header, navigation, footer
    ├── PublicHomeView / AppLoginView / RegisterView
    ├── MyApplicationView / TeamView
    └── SetupView / AdminRolesView / AuditView / SessionsView
```

The design follows the website's "Unabdingbar" layer: tokens and
components in `src/main/frontend/themes/my-theme/styles.css`, fonts
self-hosted in the theme (see `NOTICE`).

## Origin

Started from Sven Ruppert's `core-vaadin-project-template`.

## License

European Union Public Licence 1.2 — see [`LICENSE`](LICENSE). Fonts and
images: see [`NOTICE`](NOTICE).
