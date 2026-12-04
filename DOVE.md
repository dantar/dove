# DOVE Project Reference

## Purpose

DOVE is a mobile-first warehouse-management web application. QR codes identify warehouse locations (`posto`) and inventory items (`oggetto`), so staff can scan a code to browse, place, update, photograph, move, delete, or check out stock. It also includes schema-defined item metadata, label printing, and an older order/client backend feature whose UI is not currently present.

This file is the working orientation guide for future sessions. It describes the repository as inspected on 2026-10-02; update it when features, deployment behavior, or architecture changes.

## Architecture

Four Docker services implement the application:

| Service | Technology | Responsibility |
| --- | --- | --- |
| `frontend` | Pre-built Vue SPA served by nginx | Mobile/laptop UI, camera and QR access, runtime endpoint configuration. |
| `backend` | Java 21, Spring Boot 3.3.4 | REST API, JWT-cookie authentication, JPA data access, dynamic search, and filesystem image management. |
| `database` | PostgreSQL 18 with `ltree` | Persistent relational data, JSONB schemas and metadata, hierarchy support. |
| `flyway` | Flyway 11 | Applies incremental schema migrations after the database is healthy. |

The production reverse proxy is a separate SWAG/nginx installation on the same host (`/opt/swag`). `dove.dantar.it` proxies `/` to `frontend:80` and `/backend/` to `backend:8080` over the external `proxy` Docker network; `/images/` is served directly from the backend image directory, mounted read-only into SWAG. The SPA therefore uses relative production URLs: `/backend` and `/images`.

## Repository Layout

| Path | Contents and status |
| --- | --- |
| `dove-vue/` | Active Vue frontend source, build configuration, and its development Dockerfile. |
| `dove-rest/` | Active Spring Boot backend Maven project and Dockerfile. `target/` is generated output. |
| `database/` | Active PostgreSQL image and first-boot schema/seed scripts. |
| `flyway/sql/` | Active incremental migrations. |
| `deploy/` | Production artifact-based Docker build contexts, the compose file mirrored from the server, reference copies of the SWAG compose file and `dove.conf` site config, and a database tunnel helper. |
| `scripts/` | Build, deploy, database tunnel, and legacy initialization/deployment scripts. |
| `docker/` | Older local compose setup; see development notes for its migration-volume issue. |
| `sql/` | Historical/manual schema dumps and SQL, not the active initialization/migration source. |
| `postman/collection.json` | Small, outdated Postman collection for login and location checks. |
| `resources/` | SVG logos and a one-line product TODO. |

Repository history is active through the checkout UI work. Untracked files at inspection time include `resources/todo.txt`, `scripts/init-db.sh`, `scripts/obsolete-deploy-prod.sh`, `sql/init-db.sql`, and `docker/images/`; treat their version-control status deliberately before committing.

## Containers and Runtime

### Production deployment

Production runs on the `dantar` host (SSH alias in `~/.ssh/config`) as compose project `dove` in `/opt/web/dove`. `scripts/deploy-dove.sh` copies `deploy/*` (except `swag/`) there, then the artifacts built by `scripts/build-dove.sh` (`dove-vue/dist/` into `frontend/dist`, `dove-rest/target/dove-rest.jar` into `backend/`), `database/init/` and `flyway/sql/`. `deploy/docker-compose.yml` overwrites the live compose file, so it must stay identical to the server's.

- Networks: `frontend` and `backend` join the external `proxy` network shared with SWAG; `backend`, `database`, and `flyway` share the project network `dove` (`dove_dove`). No host ports are published.
- Frontend: nginx on port 80; runtime config is generated from `config.template.json` using `APP_URL`, `BACKEND_URL`, and `IMAGES_URL`.
- Backend: port 8080, Actuator port 8081 internal; waits for PostgreSQL health and successful Flyway migration; images at host `backend/data/images` (mounted as `/data`), logs at `backend/data/logs`.
- Database: internal port 5432, data at host `database/data/postgresql`, dumps folder `database/dbdump` mounted as `/dbdump`, one-time scripts mounted at `/docker-entrypoint-initdb.d`.
- Flyway: uses `baselineOnMigrate=true`, then applies every `flyway/sql/V*` file.
- A placeholder `nginx` service (`container_name: dove`) serves `/opt/web/dove/html`; SWAG does not route to it.
- `deploy/export-ports.sh` exposes the internal production database through an ephemeral socat container on `dove_dove`. `scripts/db.sh` does the same and creates the SSH tunnel to `localhost:25432`.

### Local development

- Frontend needs Node `^20.19.0 || >=22.12.0`; use `npm run dev`, `npm run build`, `npm run lint`, or `npm run preview` from `dove-vue/`.
- Backend is Maven-based; `mvn clean package` from `dove-rest/` produces the jar consumed by Docker.
- `docker/docker-compose.yml` is an older local stack on ports 9180/9181 and PostgreSQL 15432. Its Flyway volume is `./flyway/sql`, relative to `docker/`, although migrations are stored at repository-root `flyway/sql`; migrations will not mount unless the compose file or directory layout is corrected.
- The deployment Dockerfiles in `deploy/` consume already-built artifacts. The component Dockerfiles in `dove-vue/` and `dove-rest/` are separate alternatives; the frontend one builds itself, while the backend one also copies a prebuilt jar.

## Frontend

### Stack and configuration

- Vue 3.5 Composition API, TypeScript 5.9, Vite 7, Vue Router 4, Pinia 3, Axios, Sass, `html5-qrcode`, `qrcode.vue`, DiceBear, and UUID v4.
- `src/main.ts` fetches `/config.json` before mounting the application. Axios is configured with `withCredentials`, so the backend's JWT cookie is used.
- Vite aliases `@` to `src`. The SPA uses HTML5 history and nginx history fallback.
- ESLint, Oxlint, and `vue-tsc --build` are configured; no frontend automated tests exist.

### Installable PWA

- `vite-plugin-pwa` (configured in `vite.config.ts`) generates `manifest.webmanifest` (`display: standalone`, `start_url`/`scope` `/`, theme `#1f4e79`) and a Workbox service worker `sw.js` that precaches **only the built app shell**. `/backend/*`, `/images/*` and `config.json` are never cached or intercepted, so there is no offline data; without a network the app cannot start because `config.json` is fetched before mounting.
- Updates are prompt-based: `PwaUpdatePrompt.vue` registers the service worker, checks for a new version hourly and when the app becomes visible, and shows "Nuova versione disponibile" with an Aggiorna button. A deploy therefore reaches installed apps only after the user accepts.
- Icons: the source is `public/dove-icon.svg` (archive-box glyph plus "Dove" lettering as stroked paths, full-bleed, artwork inside the maskable safe zone). The PNGs, `apple-touch-icon-180x180.png` and `favicon.ico` are generated once with `npx pwa-assets-generator` (config in `pwa-assets.config.ts`) and committed; rerun it after changing the SVG.
- `index.html` carries the iOS/cross-platform tags (`apple-touch-icon`, `apple-mobile-web-app-title`, `theme-color`, `viewport-fit=cover`); the header and the floating actions button pad for `env(safe-area-inset-*)`.
- `deploy/frontend/nginx.conf` serves `index.html`, SPA routes, `sw.js`, `registerSW.js`, `manifest.webmanifest` (as `application/manifest+json`) and `config.json` with `Cache-Control: no-cache`, and `/assets/*` (content-hashed) as `immutable` for a year.
- Platform notes: Android Chromium browsers offer "Install app" automatically; iOS/iPadOS installs only through Share → Add to Home Screen, and the installed app has its own cookie jar, so users log in again there; desktop Chrome/Edge install from the address bar.

### User-facing features

- Login and active-repository selection from `src/stores/logged-user.ts` and `src/services/backend-auth.ts`.
- App shell (`App.vue`): a sticky header with the menu button, the app name and the logged user's name. The main menu (`ActionsMenu.vue`, shared with the Azioni popup of `ActionsFab.vue`) is a single level in three labelled groups, each title preceded by an icon: Ricerca (QR code search, advanced search); Archivio, the user's repositories (always listed, the active one bold with a checked archive icon; clicking makes it the active repository and opens its Mappa fully expanded, with the current Posto highlighted; tapping a node navigates there); and Altro, with print labels and logout.
- Location details (`PostoDetails.vue`): a compact header (`PostoTitle.vue`) with the ancestor path, followed by the location's items. An icon-only back button (`BackButton.vue`) at the left of the header opens the parent location; a repository root has none. Tapping the header opens the "Mappa" popup (`PostoMappa.vue`, `PostoTreeNode.vue`; also used in `pick` mode to choose a destination): the repository tree, where each node is a button with the location's identicon and item count; a square chevron toggle rotates 90° to expand or collapse, and leaves show a disabled dot toggle so siblings stay aligned; the repository root has no toggle and is always expanded, the current location highlighted and its ancestors expanded; tapping a node navigates to it. In `pick` mode the current location cannot be picked, and the `excludeSubtree` prop also disables a location being moved, its whole subtree and its current parent (disabled nodes stay expandable). A floating pen+plus button (`ActionsFab.vue`) opens the actions popup in three labelled groups: Oggetto (add items by QR), Posto (rename the location, add a child location by QR, then navigate to it) and Sposta (move the location with its whole subtree into another location of the same repository, picked from the Mappa or by scanning its QR; absent on a repository root). A short message under the header reports the move's outcome. `PostoHeader.vue` (inline renaming) is no longer used by any page.
- Object details (`OggettoDetails.vue`): a header with a back button to the item's location, the location path (`PostoPath.vue`) and the item name (an inline name input for unnamed items), then the item card and its gallery. Tapping the header opens the Mappa with the item's location highlighted. The floating actions button has three labelled groups: Oggetto (edit, add photos with `AddPhotosButton.vue`/`CameraAdvanced.vue`), Sposta (pick a location from the Mappa, `PostoMappa` in `pick` mode, or scan a location QR) and Consegne (one "Consegna <schema>" button per repository checkout schema, then Elimina, so the group is always shown). In the UI, checkout is called "consegna" (plural "consegne"). Image popup sets the cover or deletes a photo.
- Carrelli (shared item carts, `stores/carrelli.ts`): a cart belongs to one repository and is shared by users through `carrello_utente`, where each member has their own `attivo`/`inattivo` state (the creator starts `attivo`, an added member `inattivo`). `CarrelliPage.vue` (`/carrelli`) lists the user's carts with `CarrelloSummary.vue` (identicon from the cart id, name, description, repository, item count, members with their state) and creates new ones. `CarrelloDetails.vue` (`/carrello/:uuid`) lists the selected items with who added each (shown when it is not the current user). Items deselected there stay listed, greyed out, and can be reselected until the page is left. Its actions popup offers Sposta (Mappa pick or QR) of every selected item, which keeps them selected, plus Attiva/Disattiva, Modifica, Aggiungi utente (users with access to the cart's repository) and Esci dal carrello (the last member leaving deletes the cart). For every cart the user has active in an item's repository, `CarrelloToggle.vue` adds a select/deselect button (a cart icon, `cart-check` with a check mark when selected) to that item in Posto contents, search results and Oggetto details. The main menu has a Carrelli group: "I miei carrelli", then one button per active cart with its identicon, name and item count. Opening the menu reloads the carts.
- Five-second undo windows for object deletion and checkout: `undoable-actions.ts` and `UndoableActionsStack.vue`.
- Repository-configured item forms with text (multi-line), string (single-line), chips, stars, and quantity field components; the frontend dynamically renders schema fields from the authenticated user's repository data.
- Search (`/search`, `SearchPage.vue`, `search-data.ts`): the page shows the active repository's identicon and name, then one of two views, kept in the store (with the criteria) until the repository changes, so returning from an item restores them. The builder lists the criteria (one card each, rendered by `SearchCriterio.vue`, with a trash button), "Aggiungi filtro", "Elimina filtri" (clears all criteria) and "Cerca" (disabled with no criteria). "Aggiungi filtro" opens stacked popups (`SearchFilterPicker.vue`): Nome, ID, or "Campo di scheda «name»" per schema, which lists that schema's fields (only `text`, `string`, `chips` and `stars` are selectable; others show "non ricercabile"); the chosen filter's widget (`SearchNomeWidget.vue`, `SearchIdWidget.vue`, or the field's search component) is followed by a "Conferma filtro" button on its own row (teleported out of the widget's slot with `<Teleport defer>`) that adds a copy of the criterion and closes all popups. Cerca switches to the results view: a back button to the builder, the criteria used, a spinner while the request runs (or an error message), then the found items with infinite scrolling (page size five). Criteria are combined with AND and always restricted to the search's repository. A chips criterion matches items that have all the chosen chips (`operator: 'all'`; the backend still accepts `'any'`). Nome matches `oggetto.nome` (contains/equals, optional case match); ID matches the item id case-insensitively (contains/equals, so the 8-character prefix works). A stars criterion is a range `{minValue, maxValue}` picked on clickable stars (`SchedaOggettoCampoStarsSearch.vue`): the first click selects one star, a click on another star while exactly one is selected selects the range between them, a click on a selected star (or outside a selected range) leaves only that star; the backend matches `minValue <= value <= maxValue` (bounds swapped if reversed; items without the value never match). Nested chips (`DataChipsEdit.vue`, `DataChipsShow.vue`) are drawn as a tree with ├─/└─ connector lines from the global `assets/components/_data-chips.scss`. `contains` matches `%` and `_` literally.
- QR scanning supports rear-camera preference, manual entry, UUID generation, single/multiple scans, device switch, and torch when available. `/qr/:uuid` resolves an ID and redirects to the correct item or location.
- Print-label screen (`/print`) makes configurable A4 SVG QR-label grids with deterministic identicons and browser printing.

### Routes

`/`, `/search`, `/posto/:uuid`, `/oggetto/:uuid`, `/qr/:uuid`, `/print`, `/carrelli`, and `/carrello/:uuid` are the useful routes. `/browse` incorrectly mounts a component that requires a UUID, while `/about`, `/camera`, and `/advanced` are placeholder/demo routes. Router-level guards are absent; `App.vue` conditionally shows the login view after its initial `/user` check.

### Current frontend gaps

- Quantity search renders and initializes the text-search behavior and the backend has no builder for it, so the filter picker does not offer it.
- `string` fields have their own search component (contains/equals operator, case option); the backend `SearchService` handles `text` and `string` with the same specification builder.
- Home and About are placeholders. `CameraSquare.vue`, `CameraUpload.vue`, `NodeDetails.vue`, several models/services, and the template counter store are unused or incomplete.
- The bearer-token helper is ineffective: login assigns `config.token` rather than the Pinia ref's `.value`; cookie authentication is the actual path.
- `dove-vue/README.md` is still the generated Vite template.

## Backend

### Stack and configuration

- Spring MVC servlet application with JPA/Hibernate, PostgreSQL JDBC, Spring Security, JWT (`jjwt`), BCrypt, TOTP support, Jackson/Hypersistence JSON, Actuator, and Caffeine. WebFlux is also declared but not evidently used.
- Configuration: `dove-rest/src/main/resources/application.properties`. Database settings come from `DEPS_DB_*`; Hibernate DDL is disabled, application port is 8080, and management port is 8081.
- Images are stored below `APP_PICTURES_DIR` (`/data` in production); the backend has no object-storage service.
- No Java test source files exist despite test dependencies in `pom.xml`.

### Authentication and authorization

- `POST /authenticate` is public. It authenticates user/password, returns a JWT plus user/repository data, and sets an HttpOnly `auth_token` cookie. Tokens last 8 hours.
- Authentication accepts the cookie first or a Bearer JWT. All regular API routes require a logged-in user; OPTIONS and public Actuator GETs are allowed.
- `POST /logout` only clears the cookie. The token blacklist model/service exists but logout does not add a token to it.
- Every authenticated account has one `user` authority. There is no route-level repository, ownership, or role authorization, so authenticated users can access and alter broadly by identifier.
- The code contains unexposed/incomplete TOTP primitives. MFA is always reported disabled and has no HTTP setup or verification flow.

### API surface

All routes below require authentication unless noted otherwise.

| Route | Operations |
| --- | --- |
| `/authenticate` | `POST` public login. |
| `/user`, `/logout`, `/hash` | Current user, cookie logout, and authenticated BCrypt hashing utility. |
| `/app/alive`, `/app/config` | Health-like boolean and active profile information. |
| `/posto`, `/posto/{uuid}` | List, read, and save locations. |
| `/posto/{branch}`, `/posto/{parent}/{branch}` | Create root or child locations. |
| `/posto/{main}/codes` | Associate/reuse scanned object codes at a location. |
| `/posto/{id}/sposta/{idDest}` | `POST` moves a non-root location, with its whole subtree, under `idDest` (same repo, not inside its own subtree) by rewriting `percorso` of every moved row; returns the moved location's `PostoBrowseDto`. |
| `/repo/{uuid}/tree` | `GET` the whole location tree of a repository root as nested `PostoTreeNodeDto` (`repo`, `posto`, `posti`, `numeroOggetti`); fails for non-root ids. Feeds the Mappa popup. |
| `/oggetto`, `/oggetto/{uuid}` | List, read, create/save, or delete items. |
| `/oggetto/{uuid}/picture`, `/gallery/{uuid}`, `/picture/{uuid}/{code}` | Add one image, add many images, or delete an image. |
| `/oggetto/{id}/drop/{prefix}`, `/oggetto/{id}/checkout` | Prefix/rekey an item ID, or snapshot it into checkout and remove the active item/images. |
| `/browse/root`, `/browse/posto/{uuid}`, `/browse/oggetto/{uuid}` | Navigation DTOs for roots, locations, and items. `POST /browse/posto/{uuid}/add/{item}` adds/creates an item at a location. |
| `/any/{uuid}`, `/any/{uuid}/browse`, `/broker/{uuid}` | Lightweight QR ID resolution and mixed location/item lookup. |
| `/schema/list` | Repository schemas. |
| `/oggetto/list`, `/oggetto/{tipo}/list`, `/search/oggetto` | Item listings and paginated schema/JSONB search. The type-filter route currently returns all objects. |
| `/carrello` | `GET` the logged user's carts (`CarrelloDto`: own `stato`, members with state, `numeroOggetti`); `POST` creates one in a repository the user can access. |
| `/carrello/{id}` | `GET` the cart with its selected items (`CarrelloBrowseDto`; each item with the user who selected it); `POST` edits name/description. All `/carrello/{id}/**` routes return an error unless the logged user is a member. |
| `/carrello/{id}/stato/{attivo\|inattivo}`, `/carrello/{id}/utente` | Set the user's own state; `DELETE` leaves the cart (the last member leaving deletes it). |
| `/carrello/{id}/candidati`, `/carrello/{id}/utente/{idUtente}` | Users with access to the cart's repository who are not members; add one as `inattivo`. |
| `/carrello/{id}/oggetto/{idOggetto}` | `PUT` selects (same repository only), `DELETE` deselects; both return the updated `CarrelloDto`. |
| `/carrello/{id}/sposta/{idPosto}` | Moves every selected item to a Posto of the cart's repository; items stay selected. |
| `/ordine/aperti`, `/ordine/{id}`, `/ordine/new/{client}`, `/ordine/{order}/{item}` | Open orders, order retrieval/creation, and item-order linking. No current Vue UI uses these routes. |

Items returned by `/browse/posto`, `/browse/oggetto`, `/any/{uuid}/browse`, `/oggetto/{uuid}`, `/posto/{main}/codes` and `/search/oggetto` carry `carrelli`: the ids of the logged user's active carts that contain the item (`CarrelloService.annotaSelezioni`).

### Backend implementation cautions

- Every error response reaches the client as 401: Spring Security does not permit the internal `/error` dispatch, so `ResponseStatusException` statuses (400/403/404) and 500s are all reported as 401. No frontend code reacts to 401, but clients cannot tell errors apart. Permitting `DispatcherType.ERROR` in `SecurityConfig` would fix it.

- Login appears broken: `CustomAuthenticationProvider` advertises normal username/password-token support but only handles its custom MFA token; it is also manually constructed, so its autowired dependencies are not injected.
- The default JWT HMAC secret is committed in application properties. Cookie security/SameSite is not explicit, CSRF is disabled despite cookie authentication, and default CORS `app.url` is empty.
- Password-bearing login DTOs are debug-logged via Lombok `@Data`; `/hash` is a password-hashing oracle for every authenticated user.
- Image operations use unvalidated base64 data and client path variables as filesystem paths, with no size/type validation; path traversal and partial database/file failures need addressing before exposing untrusted users.
- Many controller paths use `Optional.get()` or generic runtime exceptions, so expected not-found/validation errors likely become HTTP 500 responses.
- Search constrains results to the requested repository (`Oggetto.repo`) but does not check that the logged user has access to that repository; the chips JSONPath quotes and escapes the field id and chip values (`SearchService.jsonPathString`), but there are still no request limits.

## Database and Migrations

### Active schema

`database/init/init-002.sql` creates `oggetto`, with its foreign key to `repo_schemi`, before `repo_schemi` exists, so a fresh volume fails to initialize (found on 2026-12-03 with a scratch PostgreSQL 18 container). Existing volumes are unaffected.

`database/init/init-000.sql` enables `ltree` and creates an implicit `varchar` to `ltree` cast. `init-002.sql` creates the main schema, and `init-003.sql` adds an admin seed, a `Magazzino` root location, and example accessory/clothing schemas. PostgreSQL initialization runs only for a new data volume.

| Table/view | Key purpose |
| --- | --- |
| `posto` | Warehouse location with dotted `ltree` path and optional thumbnail. |
| `oggetto` | Item ID, owning location, repository, display name, JSONB metadata, thumbnail, and timestamps. |
| `repo_schemi` | A root repository/location's JSONB item schemas and checkout form schema. |
| `breadcrumbs` | View deriving ordered ancestors from `posto.percorso`. |
| `utente`, `utente_repo` | User credentials/account flags and assigned repositories. |
| `cliente`, `utente_cliente` | Clients and users permitted to view their open orders. |
| `ordine`, `oggetto_ordine` | Orders and the selected item per order relationship. |
| `checkout` | Snapshots of checked-out items and form data. |
| `carrello` | Cart: UUID id, repository (`repo_schemi`), name, optional description, timestamps. |
| `carrello_utente` | Cart members (`utente.id`) with their own `stato` (`attivo`/`inattivo`). |
| `carrello_oggetto` | Selected items of a cart and the `utente.id` who selected them (set to null if that account is deleted). Removing or checking out an item removes it from its carts; re-keying an item follows it. |
| `token_blacklist` | Persisted JWT invalidation records, currently not used during logout. |

Relationships are primarily ID columns and service/repository queries rather than JPA associations. `oggetto.repo` references `repo_schemi`; location hierarchy is calculated by `ltree`, not a parent-ID column.

### Flyway

- `V202605091519__oggetto-timestamps.sql` ensures `registrato`/`modificato` and their update trigger on `oggetto`.
- `V202605191922__repo-checkout.sql` adds `repo_schemi.checkout` and the `checkout` table.
- The latter migration creates `trigger_checkout_modificato` on `oggetto`, not `checkout`; its name and target indicate a likely migration defect. It also relies on the prior migration's `aggiorna_modificato()` function.
- `V202611281500__tipo-attrezzatura-accessorio.sql` sets the Attrezzatura/Accessorio `tipo` chip trees on the production Magazzino repo.
- `V202612011200__magazzino-consegne.sql` sets the production Magazzino checkout schemas: Associazione (`nome` chips, `note` text) and Utente (`cognome`, `nome`, `codice-fiscale` strings, `note` text).
- `V202612031200__carrelli.sql` adds the `carrello`, `carrello_utente` and `carrello_oggetto` tables.

`sql/` contains historical dumps and manual setup scripts. Do not use it as the source of truth for a new deployment; use `database/init/` plus Flyway.

## Domain Model and Features

- A repository is rooted at a `posto` and has schemas in `repo_schemi`; a user's `utente_repo` records determine repositories returned at login.
- A location's `percorso` is its ancestor chain; child paths append a UUID after hyphens are converted to underscores for `ltree` compatibility.
- Each item has a flexible JSONB `scheda` selected by a schema type. Current seed schemas include `accessorio` with stars/text fields and `vestiti` with chips for age, sex, and season.
- Item pictures are files under an item-ID directory; the API returns image IDs, with the frontend constructing their public URL.
- Checkout snapshots an item's JSON and supplied checkout form before deleting the source item and its images. It is not an order fulfillment workflow.
- Orders retain a separate legacy model: client-specific `nuovo` orders and `selezionato` item lines. Backend support exists but is not integrated into the Vue application.

## API Surface

The route table in the Backend section is the source index. Request and response shapes are represented by controller DTOs and entities under `dove-rest/src/main/java/it/dantar/cav/mvc/` and `entities/`; no OpenAPI contract exists.

`postman/collection.json` only covers basic location retrieval, login, and `/app/alive`. It is stale: it defaults to port 8180 rather than the backend endpoint and includes an unused empty authenticate request.

## Configuration

| Variable | Production value/use |
| --- | --- |
| `APP_URL` | `https://dove.dantar.it`; backend CORS allowed origin and frontend runtime value. |
| `BACKEND_URL` | `/backend`; SPA API base path through SWAG. |
| `IMAGES_URL` | `/images`; SPA image base path served by SWAG. |
| `DEPS_DB_URL`, `DEPS_DB_DBNAME`, `DEPS_DB_USERNAME`, `DEPS_DB_PASSWORD` | Spring datasource components. Docker compose supplies the internal database hostname and default local credentials. |
| `APP_PICTURES_DIR` | Filesystem root for backend image storage, `/data` in deployed compose. |
| `LOGGING_FILE_NAME` | Backend log path, `/logs/backend.log` in deployed compose. |

Database credentials and an initial admin password are presently embedded in deployment/init materials. Replace them and move secrets out of tracked configuration before any broader or untrusted deployment.

## Development Workflow

1. Start with the relevant component: `dove-vue/` for UI/API-consumer work, `dove-rest/` for REST/data behavior, `database/init/` and `flyway/sql/` for schema changes, and `deploy/` for the artifact deployment path.
2. For backend changes, package with `mvn clean package`; for frontend changes, use `npm ci` then `npm run build`. `scripts/build-dove.sh` performs both and assumes the local NVM installation at `/home/daniele/.nvm/nvm.sh`.
3. Add only forward-only, timestamp-named Flyway migrations for changes to initialized database structure. Never modify a migration already applied to a shared environment.
4. Run `scripts/deploy-dove.sh` only when intentionally deploying: it stops early if the frontend or backend artifacts are missing, rsyncs deployment files and artifacts to `dantar:/opt/web/dove`, then runs `docker compose up -d --build --remove-orphans` to rebuild images and recreate only changed containers.
5. Treat `obsolete-deploy-prod.sh` as historical Angular-era deployment code. `scripts/init-db.sh` targets a host PostgreSQL user and the legacy `sql/init-db.sql`, not the Docker initialization flow.

## Testing and Quality

- Backend: Maven test dependencies/plugins exist, but `src/test` is absent.
- Frontend: type checks occur as part of `npm run build`; linting is available through `npm run lint`; automated browser/unit test tooling is absent.
- No CI workflow was found.
- Prioritize tests around login/authentication, repository authorization, QR resolution, location path construction, item checkout/file consistency, and Flyway migration against an initialized database.

## Current State and Gaps

- Product TODO in `resources/todo.txt`: decide where to place the confirmation control after scanning codes.
- The checkout UI and backend work are recent. Validate their end-to-end behavior, particularly undo, image cleanup, and checkout migration/schema data.
- Resolve the broken/ambiguous custom authentication provider before relying on login in a clean deployment.
- Complete or remove inactive MFA, camera, schema-search, order, and placeholder UI code to keep the operational surface clear.
- Add authorization boundaries before multiple users or repositories are trusted with shared deployment access.
- Fix production-grade secret management, cookie/CORS/CSRF behavior, image validation, structured errors, and test coverage.

## Session Notes

When adding future session notes, record the date, branch/commit, what changed, verification performed, and any intentionally deferred concern. Keep confirmed project behavior in the sections above rather than duplicating it here.

- 2026-10-29 (main, after 87f8b7a): production moved to the new `dantar` server at `/opt/web/dove`, using a `proxy`-network layout. `scripts/deploy-dove.sh`, `deploy/docker-compose.yml`, `deploy/swag/`, and `deploy/export-ports.sh` were updated to match the live server (verified by diffing the compose file and by an rsync dry run). Production had only `V202605091519` applied; the next deploy applies `V202605191922__repo-checkout.sql` for the first time — dump the database first.
- 2026-12-01 (mobile-frontend, uncommitted changes on top of 8bda5a7): deployed the Consegne UI and the `string` field type. Flyway applied `V202612011200__magazzino-consegne.sql`, so production is now at v202612011200. Verified: the Flyway log and `flyway_schema_history` show the migration applied, the Magazzino repo has the Associazione and Utente checkout schemas, the backend is healthy and the frontend returns 200. Not verified: an in-app consegna. Backup taken first: `/opt/web/dove/database/dbdump/pre-consegne-20261201-194709.dump`.
- 2026-12-03 (main, 421509b "Carrelli with Sposta"): added Carrelli (shared carts with the Sposta action): migration `V202612031200__carrelli.sql`, `Carrello*` entities/DAOs, `CarrelloService`/`CarrelloController`, the `carrelli` field on returned items, and the Vue cart pages, store, toggles and menu group. Verified on a scratch PostgreSQL 18 container (init scripts applied by hand, then every migration): the migration applies, the backend starts (JPQL validated), and a curl run with two members and one outsider covered create, select/deselect, annotations in Posto/Oggetto/search responses, who-added, candidates/add member, activation, Sposta (other-repo destinations refused), edit, item deletion cascading out of the cart, and leaving down to cart deletion. The local Dove DB, which had only the Flyway baseline (see the local compose mount problem), was dumped to the session scratchpad and then migrated to v202612031200 by a one-off Flyway container.
- 2026-12-03 (main, bfc9f3b "Carrello selected icon"): the cart toggles (`CarrelloToggle.vue` and the item buttons in `CarrelloDetails.vue`) use a cart icon, with the new `cart-check` Heroicon when selected; the user then redrew its check mark. Deployed to production from this commit: backup `/opt/web/dove/database/dbdump/pre-carrelli-20261203-124537.dump` taken first, Flyway applied `V202612031200__carrelli.sql` (production now at v202612031200, the three cart tables present), the backend healthy and the frontend 200.
- 2026-12-03 (main, 2595544 "Sposta posto"): added Sposta for Posto: `POST /posto/{id}/sposta/{idDest}` (`EsploraController`, bulk `PostoDao.spostaSottoalbero`, `Posto.ownPath()` helper now also used by `nuovoBranch` and `browsePosto`), Sposta (Mappa)/(QR) on non-root Posto pages, and `PostoMappa`'s `excludeSubtree` prop. Oggetto already had Sposta (Mappa/QR). The Posto and Oggetto action popups were regrouped (Posto: Oggetto/Posto/Sposta; Oggetto: Oggetto/Sposta/Consegne with Elimina last). Verified with curl on a scratch PostgreSQL container: a move rewrites the paths of the whole subtree, items keep their `id_posto`, a move into the current parent is a harmless no-op, and moves into self or subtree, into another repo, or of a repo root leave the data unchanged (they reach the client as 401, see the error masking above). `mvn clean package` and `npm run type-check` pass; ESLint reports only errors that predate the change. Deployed to production from this commit (no migration, so no backup): Flyway reported the schema up to date, the backend is healthy, the frontend returns 200, and the live bundle contains the Posto Sposta code. Not verified: the Posto Sposta UI and the regrouped menus in a browser, or carts used in-app in production.
- 2026-12-03 (main, uncommitted, on top of 2595544): chips search now requires all chosen chips (`SearchService` joins one `exists(...)` per chip with `&&`; `||` only for an explicit `operator: 'any'`; empty options match everything), and search criteria are rendered as HTML by the new `SearchCriterio.vue` instead of JSON. Verified with curl on a scratch PostgreSQL container: with items {a}, {a,b}, {b}, a search for [a,b] returns only {a,b} (`all` or no operator), `any` returns all three, [a] returns {a} and {a,b}, a chip containing a double quote matches, and an empty list matches everything. `mvn clean package` and `npm run type-check` pass; the new component lints clean, and the touched files keep only errors that predate this change. Not verified: the search page in a browser. Not deployed.
- 2026-12-04 (main, uncommitted): rewrote the search page as a builder/results flow with stacked filter popups (`SearchFilterPicker.vue`, `SearchNomeWidget.vue`, `SearchIdWidget.vue`; `plus` and `magnifying-glass` icons in `Heroicon.vue`); builder state moved into `search-data.ts`. Backend: `SearchRequestFormCriteria.tipo` dispatches `nome` and `id` criteria (shared `textPredicate`, LIKE wildcards escaped), and every search is now restricted to its repository. Verified with curl on a scratch PostgreSQL container with items in two repositories: Nome contains (with and without case), Nome equals, ID by upper-case 8-character prefix, Nome AND a text field, `50%` and `_` matched literally, a legacy criterion without `tipo`, and no item from the other repository returned. `mvn clean package`, `npm run type-check`, `npm run build` and eslint on the new/changed components pass. Not verified: the page in a browser. Not deployed.
- 2026-12-04 (main, uncommitted): stars search widget (range of stars, click rules as described under Search) with a `stars` builder in `SearchService` (`exists($.values."campo" ? (@ >= min && @ <= max))`); `initSearch` for stars now starts at 0/0 (nothing selected). Nested chips got tree connector lines (option A of two proposed; the other was plain vertical rails), in the global `_data-chips.scss` replacing the scoped `.data-chip-tree` rules. Verified with curl on a scratch PostgreSQL container (stato 1/3/5/missing): 3..3, 2..5, reversed 5..2, 1..5, empty 0..0, and stars AND Nome; the chip lines were checked on a static page using the built CSS (nested levels, last-child elbow, wrapped label). The stars widget itself was not tried in a browser. Not deployed.
