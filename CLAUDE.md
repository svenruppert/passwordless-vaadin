# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

my.skadisquad.com — applications for SkadiSquad, an arctic winter training. Companion code of the article series "Passwordless Vaadin: From Passkeys to Hardware Keys"; this repository becomes public (one tag per part), so it must never contain credentials, server/proxy configuration, deployment scripts with host data or personal data. Started from `core-vaadin-project-template`. Vaadin Flow 25.3 application using Java 26, packaged as a WAR, deployed on Jetty 12.1. Uses `vaadin-core` (free components only, Hilla disabled). Parent POM is `com.svenruppert:dependencies:06.02.05` which provides plugin and dependency version management. **`pom.xml` is the authoritative version reference — see "Source of truth" at the end of this file.**

## Build & Run Commands

```bash
# Run dev server (default goal is jetty:run)
./mvnw

# Compile only
./mvnw compile

# Run unit tests
./mvnw test

# Run a single test
./mvnw test -Dtest=ClassName#methodName

# Production build (optimized frontend bundle)
./mvnw package -Pproduction

# Mutation testing with PiTest + per-package coverage gate
./mvnw -P_mutation-gate \
       org.pitest:pitest-maven:mutationCoverage \
       verify

# Standalone fat-jar (java -jar target/application.jar)
./mvnw -P production,_shadejar -DskipTests package

# Check for dependency updates
./mvnw versions:display-dependency-updates
```

## Architecture

- **AppShell** (`com.skadisquad.my.AppShell`) - App shell configurator. Sets viewport, PWA metadata, the `my-theme` Lumo theme, and enables `@Push` (server push via WebSocket).
- **AppServlet** (`com.skadisquad.my.AppServlet`) - Custom `VaadinServlet`. Mapped + configured via `src/main/webapp/WEB-INF/web.xml`, where the critical `i18n.provider` init-param points at `com.skadisquad.my.i18n.AppI18NProvider` (Vaadin V25 ignores `META-INF/services` for `I18NProvider`).
- **MainLayout** (`com.skadisquad.my.views.MainLayout`) - `RouterLayout` with header (logo, permission-based navigation, `DE · EN` switch, sign in/out) and footer (links to the website's privacy notice and imprint). Login, registration and setup are standalone routes.
- **Views** are in `com.skadisquad.my.views`. Each view declares a `public static final String NAV` constant used for routing and nav links. Public: `PublicHomeView` (`/`), `AppLoginView` (`/login`), `RegisterView` (`/register`, applicant self-registration), `SetupView` (`/setup`, first-admin bootstrap). Applicant: `MyApplicationView` (`/my-application`, `@VisibleFor(APPLICANT)`). Team: `TeamView` (`/team`, `@VisibleFor(TEAM)`). Admin: `AuditView`, `SessionsView`, `AdminRolesView` (`@RequiresPermission`). `LandingTarget` picks the post-login view per role. Views stay thin and call the services.
- **Domain** (`com.skadisquad.my.domain`) - `Application` (owner id, `ApplicationContent` with one value object per form section, `ApplicationStatus` DRAFT/SUBMITTED/IN_REVIEW/ACCEPTED/REJECTED, timestamps, decision note). Option enums keep the website form's values. `ApplicationContent.normalized()` enforces: no health data without explicit consent.
- **Services** (`com.skadisquad.my.service`) - `ApplicationService` (draft, submit, withdraw, delete, team review), `RegistrationService` (self-registration, role APPLICANT, rate limit), `AccountService` (delete application, account and sessions). Providers (`ApplicationServiceProvider`, `RegistrationService.setShared`) let tests swap in heap-backed instances.
- **Persistence** - `AppDataRoot` is the root of the app's Eclipse Store (`app-store/` under the data directory) and holds users and applications; stores written by the template (`AppUsersRoot`) are migrated on first bind.
- **Roles** (`AuthorizationRole`): `ADMIN` (operations; the bootstrap admin gets `ADMIN` + `TEAM`), `TEAM` (reviews applications), `APPLICANT` (own application only). Role → permission table in `AppAuthorizationService`.
- **Session cookie** - `SessionCookieConfigurer` (`@WebListener`) names the session cookie `SKADIMY_SESSION` (HttpOnly) instead of `JSESSIONID`.
- **WebAuthn** - will be hand-built on webauthn4j in later parts of the series. Do not add `jCustos-webauthn*`.
- **i18n** - Translation bundles in `src/main/resources/vaadin-i18n/translations*.properties` (root = English, `_de` = German). German is the default UI language (`AppLocales`, override `app.default.locale`); Surefire sets `app.default.locale=en` so tests assert on the English fallbacks. Views implement `I18nSupport` and call `tr(K_KEY, "English fallback")`. Custom `AppI18NProvider` defeats the JVM-default-locale `ResourceBundle` fallback bug.
- **Storage paths** - Single point of truth: `com.skadisquad.my.security.storage.AppStoragePaths`. Production defaults to `./data/`; tests fork with `-Dapp.storage.dir=target/test-data` via Surefire `<systemPropertyVariables>`.
- **Frontend** - Theme `src/main/frontend/themes/my-theme/` carries the website's "Unabdingbar" design (tokens, Lumo mapping, `sq-*` classes, self-hosted fonts, logo and hero image); see `docs/DESIGN_SYSTEM.md`. The `generated/` directory is auto-generated by Vaadin and should not be edited.
- **Fat jar** - `Application` starts embedded Jetty with `AppServlet` (production mode, `i18n.provider`); `app.host`/`APP_HOST`, `app.port`/`APP_PORT`, `app.forwarded`/`APP_FORWARDED` (trust proxy headers), `app.storage.dir`/`APP_STORAGE_DIR`. See README.md.

## Key Configuration

- `.mvn/maven.config` forces `-U` (update snapshots), strict test failures, verbose plugin validation.
- Java 26 is required: jCustos 00.85.00 ships class-file version 70 (Java 26), so the build and the runtime cannot go below 26.
- `.mvn/jvm.config` sets heap limits and `--enable-native-access=ALL-UNNAMED`.
- Maven enforcer requires Maven >= 3.9.9.
- PiTest targets `com.skadisquad.*` prod classes and `junit.com.skadisquad.*` test classes.
- Test convention: test classes go under `junit.com.skadisquad.*` package (not the standard `com.skadisquad.*`).
- Surefire passes `-Dapp.storage.dir=${project.build.directory}/test-data` so tests never touch the repo-rooted `./data/` tree.
- PIT forks its own minion JVMs and does **not** inherit Surefire's `<systemPropertyVariables>`, so the pitest plugin repeats the same two properties via `<jvmArgs>` — pointed at `target/pit-test-data`, a separate tree from Surefire's. Without this the mutation run writes the repo-rooted `./data/`; sharing one tree instead makes a later plain `mvn test` fail to reopen the store.
- SpotBugs (`spotbugs:check`, bound by the parent POM at `verify`) reads `tools/spotbugs-exclude.xml`, which scopes out `CT_CONSTRUCTOR_THROW` for `com.skadisquad.my.views` only.
- Surefire also passes `-Dapp.hibp.enabled=false` so `PasswordPreflight` skips the Have-I-Been-Pwned k-anonymity range call. Production runs leave this unset (default = `true`); the HIBP layer is fail-open on network errors (CWE-359), so a network outage never blocks legitimate password changes.

## Profiles

- `production` - Vaadin production frontend build with optimized bundle.
- `_java` - Additional compiler setup with newer ASM for Java 26 support.
- `_shadejar` - Builds a standalone Jetty fat-jar named `application.jar` (uses nano-vaadin-jetty 04.00.00).
- `_mutation-gate` - Runs PIT mutation coverage + `tools/pit-gate.sh` to enforce per-package floors (build fails on regression).

## Source of truth

`pom.xml` is the authoritative version reference for (Maven wrapper: `4.0.0-rc-7` in `.mvn/wrapper/maven-wrapper.properties`; dependencies resolve from `repo.jsentinel.eu/releases` first, then Maven Central): parent POM version, JDK version, Vaadin version, Jetty version, jCustos version, nano-vaadin-jetty version. Update it first, then mirror values into `CLAUDE.md` and `AGENTS.md`. Cross-check with:

```bash
./mvnw versions:display-dependency-updates
```

The current versions snapshot is:

| Property | Value |
|---|---|
| Parent (`com.svenruppert:dependencies`) | `06.02.05` |
| JDK / `maven.compiler.release` | `26` |
| `vaadin.version` | `25.3.10` |
| `jetty.version` | `12.1.12` |
| `jcustos.version` | `00.85.00` |
| `nano-vaadin-jetty.version` | `04.00.00` |
