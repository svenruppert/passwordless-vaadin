# my.skadisquad.com

Applications for **SkadiSquad**, an arctic winter training.

This repository is the companion code of the article series
**"Passwordless Vaadin: From Passkeys to Hardware Keys"**. Each part of
the series has its own tag. This first state is the starting point of
part 1: an empty application with a classic password login. Passkeys
and hardware keys (WebAuthn, built on webauthn4j) follow in later parts.

## Stack

| Concern | Choice |
|---|---|
| UI | Vaadin Flow 25.3 (`vaadin-core`), Lumo theme |
| Runtime | Java 26, Jetty 12.1 (WAR on `jetty:run`, or embedded fat-jar) |
| Security frame | jCustos: password login, sessions, roles, audit log |
| Persistence | Eclipse Store (users, sessions, audit events) |
| Tests | JUnit + Vaadin Browserless, PIT mutation testing |

## Roles and views

| Route | View | Visible for |
|---|---|---|
| `/` | Start page | everyone |
| `/login` | Login | everyone |
| `/setup` | First-admin bootstrap | until the first admin exists |
| `/my-application` | My application (placeholder) | `APPLICANT` |
| `/team` | Team area (placeholder) | `TEAM` |
| `/audit`, `/admin/sessions`, `/admin/roles` | Administration | `ADMIN` |

The bootstrap administrator gets `ADMIN` and `TEAM`. Further users
(applicants, team members) are created in the role administration.

## Quick start

```bash
./mvnw                              # default goal = jetty:run on :8080
```

The first start prints a one-time bootstrap token to the log and writes
it to `./data/jcustos/bootstrap.token`. Open `http://localhost:8080/login`
— you are redirected to `/setup` until you have used the token to create
the first administrator. Runtime data lives in `./data/` (git-ignored).

The session cookie is called `SKADIMY_SESSION` (HttpOnly), so the app
does not collide with other applications on `localhost`.

## Build commands

```bash
./mvnw clean verify                                 # compile, unit + browserless tests, SpotBugs
./mvnw -Pproduction package                         # production WAR
./mvnw -P production,_shadejar -DskipTests package  # standalone Jetty fat-jar
java -jar target/application.jar                    # run the fat-jar (127.0.0.1:8080)
./mvnw -P_mutation-gate \
       org.pitest:pitest-maven:mutationCoverage \
       verify                                       # PIT + enforce coverage floors
```

## Architecture at a glance

```
src/main/java/com/skadisquad/my/
├── Application.java             ← embedded Jetty launcher (fat-jar mode)
├── AppShell.java                ← @Push, theme, viewport
├── AppServlet.java              ← VaadinServlet
├── SessionCookieConfigurer.java ← session cookie name SKADIMY_SESSION
├── i18n/                        ← I18n.tr facade + AppI18NProvider
├── security/
│   ├── bootstrap/               ← BootstrapExtension SPI, layered wiring
│   ├── model/                   ← AppUser, persistent user directory
│   ├── roles/                   ← ADMIN / TEAM / APPLICANT, @VisibleFor
│   ├── permissions/             ← permission catalog
│   └── services/                ← authentication, authorization, password preflight
└── views/
    ├── ui/                      ← design system components
    ├── MainLayout.java          ← AppLayout shell, role-gated drawer
    ├── PublicHomeView.java      ← start page
    ├── AppLoginView.java        ← login
    ├── SetupView.java           ← first-admin bootstrap
    ├── MyApplicationView.java   ← applicant area (placeholder)
    ├── TeamView.java            ← team area (placeholder)
    └── AdminRolesView / AuditView / SessionsView
```

Branding lives in `views/ui/TemplateBrand.java` and the
`--app-brand-*` tokens in `src/main/frontend/themes/my-theme/styles.css`.
Design-system notes: [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).

## Origin

Started from Sven Ruppert's `core-vaadin-project-template`.

## License

European Union Public Licence 1.2 — see [`LICENSE`](LICENSE).
