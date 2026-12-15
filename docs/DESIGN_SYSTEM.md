# Design system

The app uses the design layer **"Unabdingbar"** of the skadisquad.com
website: dark, calm, cinematic; gold as the only accent; no rounding, no
shadows. Source of truth on the website side is
`static/css/unabdingbar.css`; this app mirrors it in
`src/main/frontend/themes/my-theme/styles.css`.

## Tokens

| Token | Value | Use |
|---|---|---|
| `--bg` | `#0B0F16` | page background |
| `--bg2` | `#121A26` | panels, fields, strip, dialogs |
| `--gold` | `#C8A15A` | accent, rubric, frames, labels |
| `--gold-hi` | `#E3C98F` | display titles, sublines, hover |
| `--text` | `#F1EBDF` | body text |
| `--muted` | `#B9B3A7` | secondary text |
| `--hair` / `--hair-soft` | gold 50 % / 22 % | hairlines |
| `--font-display` | Cinzel 500/600 | uppercase headings with letter-spacing |
| `--font-quote` | Cormorant Garamond italic 500/600 | sublines, call-to-action titles |
| `--font-sans` | Inter 400/600 | body |

Lumo's custom properties (`--lumo-*`) and the shared field properties
(`--vaadin-input-field-*`) are mapped onto these tokens, so standard
components — TextField, TextArea, Select, Checkbox, Button, Grid, Dialog,
Notification — follow the design without per-view styling. The color
scheme is fixed to dark (`@ColorScheme(DARK)` on `AppShell`).

Fonts are self-hosted in the theme (`fonts/`, `fonts.css`), images (logo,
aurora photo) in `images/`; see `NOTICE` for licences.

## Building blocks

`views/ui/Sq.java` creates the recurring elements; the look lives in the
matching `sq-*` classes:

| Helper | Class | Element |
|---|---|---|
| `Sq.rubric(text)` | `sq-rubric` | gold Cinzel rubric with the 72 px gold line |
| `Sq.title(text)` | `sq-title` | page title, Cinzel capitals |
| `Sq.subline(text)` | `sq-subline` | italic Cormorant subline in light gold |
| `Sq.lead(text)` / `Sq.muted(text)` | `sq-lead` / `sq-muted` | body paragraphs |
| `Sq.label(text)` | `sq-label` | small gold Cinzel label (panels, steps) |
| `Sq.frameLink(title, sub, target)` | `sq-frame` | gold-framed call to action |
| `Sq.textLink(text, target)` | `sq-textlink` | capitalized link with gold hairline |
| `Sq.logo(alt)` | `sq-logo` | the SkadiSquad logo |

Buttons: the default `vaadin-button` is the gold frame with italic
Cormorant text; `tertiary` is the capitalized Cinzel text link.

Further components: `MainLayout` (header, navigation, footer),
`AuthShell` (two-column login/registration frame), `LocaleSwitcher`
("DE · EN"), `views/application/*` (form sections, status steps, summary).

## Mobile

Header, hero, status steps, form columns and the auth frame wrap at
narrow widths (breakpoints 720 px / 640 px, 16 px side gutter); the team
grid scrolls horizontally inside its container.

## Template admin views

Audit, sessions and role administration keep the template's helpers
(`PageHeader`, `FilterBar`, `EmptyState`, `MetricTile`); their classes
(`app-card`, `app-tile*`, `app-empty`, `app-muted`) are restyled with the
same tokens.
