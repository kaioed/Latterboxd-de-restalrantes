# Mordida

**Mordida** is a social app for keeping track of restaurants: mark the places you **have been** ("Já fui") or **want to go** ("Quero ir"), rate them, follow friends and see what they are marking in a feed. Restaurants near you are imported automatically from OpenStreetMap and shown on a full-screen map.

> The user interface is in Brazilian Portuguese.

## Features

- **Accounts**: sign up, log in (JWT), and reset a forgotten password by email (single-use link, valid for 30 minutes).
- **Your list**: it is the home page after you log in or sign up, even if another page was open when your session ended. While it is empty it shows a "Conheça os restaurantes perto de você" card that opens Explore. Type the name of a place and suggestions appear as you type, closest first. Add it as *Já fui* (rate it by clicking 1 to 5 stars, plus an optional comment) or *Quero ir*. Regular users do not create restaurants; they pick from the ones in the app.
- **Forgiving search**: searching by name ignores upper/lower case and accents and tolerates small typos ("bolsole" finds "Boussolé", "cafe do alemao" finds "Café do Alemão"). This runs in PostgreSQL with the `unaccent` and `pg_trgm` extensions.
- **Explore**: a full-screen map with drop-shaped pins that show the food-type icon, colored by status. The "Lista de restaurantes" button, which shows how many restaurants match the filters, opens a side drawer. Its top part stays fixed and holds the segmented tabs (Perto de mim, Todos, Minha lista), a search box with a clear button, status buttons (Todos, Já fui, Quero ir, Fora) and a row of food-type chips that scrolls sideways, also with the mouse wheel. Below it, only the list scrolls; its items slide in one after another when the drawer opens. Search and filters run in the browser, with no page reload, and when nothing matches, a "Limpar filtros" button resets them. The drawer closes with × or Esc. Clicking a restaurant in the drawer moves the map to its pin; on a phone the drawer closes so the pin is visible. The admin, who has no list, lands here after logging in.
- **Location by radius**: each user sets their city (or browser geolocation), and "Perto de mim" shows restaurants within 10 km. The map opens centered on your region, without drawing the radius circle. To type the city instead, pick the state on the left and start typing: suggestions appear as you type, from the list of municipalities of that state, ignoring accents ("sao jose" finds "São José dos Pinhais"). Arrow keys move through them, Enter or Tab picks one and Esc closes the list. The website fetches each state's list once from the public [IBGE localities API](https://servicodados.ibge.gov.br/api/docs/localidades) and keeps it in memory; if IBGE is down, the field works as plain text. Coordinates are stored rounded to about 1 km for privacy. Both distances below are set in `back/src/main/resources/application.yml` (`app.localizacao.raio-km` and `cobertura-km`).
- **OpenStreetMap import**: each imported area ("zone") is a 10 km circle. When a user sets a location with no zone center within 7 km, the API imports the 50 best-known restaurants of that circle in the background. Nearby towns about 10 km apart, such as Londrina and Cambé, become separate zones. It uses Overpass, ranks results by how complete their OSM data is, and retries on failure.
- **Instagram**: a restaurant can have the Instagram account of that branch, shown as a link on its page. Imports and the admin lookup fill it from OpenStreetMap when available; the admin can also set it by hand.
- **Restaurant page**: food-type icon, name, address, the Instagram link, a **Como chegar** button with a pin icon that opens directions in Google Maps, and a small map. Under the address, a pill shows the **average rating** of everyone who went (for example "4,3 ★★★★☆ 6 avaliações · 2 querem ir"); clicking it scrolls to the reviews. Next to the map, a "Notas" card shows the average and one bar per rating, 5★ to 1★, with how many people gave each. At the bottom come the reviews: first **Amigos que foram**, the reviews of people you follow, then **Outras avaliações** from everyone else, 10 per page, each with its photos. Your own review stays in the "Minha lista" box, so it is not repeated. Who registered the restaurant is not shown there; the admin sees it in the restaurant table of the admin page.
- **Social**: the "Amigos" page (it used to be called "Pessoas") lists every regular user of Mordida, the admin excluded, as cards with a photo and a Seguir/Seguindo button. People you follow come first, under "Você segue", and the rest under "Descubra pessoas". The search box filters the cards by name as you type, ignoring accents. Following or unfollowing keeps you on the page. You can also open anyone's profile and list. The **Feed** shows, in a single centered column, the newest "Já fui" reviews of the people you follow: their photo, the rating, the comment and the photos they took at the place.
- **Likes and comments**: every review in the feed and on restaurant pages has a heart and a comment count. The heart turns red at once, with a small pop, and the number updates without reloading the page. Clicking the comment count opens the conversation below the card. You can write a comment of up to 500 characters; Enter sends it and Shift+Enter starts a new line. Comments show who wrote them and how long ago ("há 5 min", "ontem"). A comment can be deleted by whoever wrote it, by the owner of the review and by the admin. Your own review, in the "Minha lista" box of the restaurant page, shows the likes and comments it got. Each review also has its own page (`/avaliacoes/{id}`) with the conversation already open. Everything also works without JavaScript, by reloading the page.
- **Notifications**: a bell in the header shows how many unread notifications you have; the number updates every minute, and the bell swings when a new one arrives. You are notified when someone follows you, likes your review, comments on it, or comments on a review where you also commented. The Notificações page lists them, newest first, with an icon for each kind and the start of the comment; clicking one opens the profile or the review, already at the conversation. Opening the page marks them as read. Undoing the action (unliking, unfollowing) removes the notification, and nobody is notified about their own actions.
- **Profile photo**: on your profile, click "Adicionar foto" and pick an image (JPG, PNG, GIF or WebP, up to 5 MB). The browser crops and shrinks it before sending, and the API stores it as a 320×320 JPEG in the database. Re-encoding the image also drops its metadata, such as the camera's GPS location. The photo shows in the header, on the profile, on the Amigos page and in the feed.
- **Review photos**: when you mark a place as "Já fui", you can attach up to 4 photos you took there. The browser shrinks each one (longest side 1600 px, JPEG) and shows a preview before you save. The API re-encodes them and drops their metadata. Photos you already saved get an "×" to remove them. The photos show as a gallery in the feed and on the restaurant page, and clicking one opens it full screen; use the arrows, or swipe on a phone, to see the others. Switching a review to "Quero ir" deletes its photos.
- **Admin**: one admin account, defined in a local `.env` file. Only the admin registers restaurants: they type the name and address, and the app looks up the rest on OpenStreetMap (location, food type, Instagram) and fills the form for review. When the lookup finds the place on OpenStreetMap, the restaurant is saved with that place's id, so later imports never bring it in a second time (even if the name on OpenStreetMap is wrong). The admin can also delete users and restaurants and see or re-run imports. The admin account does not keep a list of its own, so restaurant pages show it no "Já fui / Quero ir" block and no "+ Avaliar restaurante" button. It is also invisible to regular users: it is left out of the Amigos page and of the people search, and its profile, its list and its Seguir button answer "not found" to anyone but the admin. When `ADMIN_EMAIL` changes, the API makes the new email the admin and turns the old admin account into a regular user, who then shows up for everyone; delete that old account if it is not needed.
- **Stays logged in**: the website session survives an app restart, so refreshing the page does not log you out. Log out with the exit icon at the right end of the top menu.
- **Design**: dark theme (`#0D0D0D` background, red `#E62E2D` accents, cream text), the app logo in the header, login screens, favicon and web app manifest, Plus Jakarta Sans and Inter fonts, card hover effects, a header whose main links sit in a track with a sliding red pill (it follows the mouse and glides from the old page to the new one) and that shrinks as you scroll, animated page changes (View Transitions where the browser supports them, otherwise a fade and a loading bar), buttons in red gradient pills that lift on hover, let a shine pass over them, send a ripple from the point you click and show a spinner while a form is being sent, "Já fui / Quero ir" choices with custom radio dots, a poster grid for lists, photo galleries with a full-screen viewer, skeleton loaders and, for regular users, a floating "+ Avaliar restaurante" button.
- **Phone layout**: on screens up to 640 px wide the site works like an app, and the computer layout does not change. The header takes a single row with the logo and round icons (city, bell, your photo, log out). The main links (Minha lista, Explorar, Amigos, Feed) move to a tab bar fixed at the bottom of the screen, which respects the iPhone's bottom safe area; the sliding pill still marks the current page. The floating button becomes a round "+" just above the bar. Lists and the Amigos page show two cards per row, the Explore drawer fills the screen with tighter spacing, and sizes are slightly smaller overall. Text fields stay at 16 px, so the iPhone does not zoom in when you tap them. All of this lives in the "Celular" block at the end of `estilo.css`.
- **Fast static files**: CSS, JS, fonts and images get a content hash in their URL (`estilo-3f9a….css`) and are cached by the browser for 7 days. A changed file gets a new URL, so users never see stale styles. Fonts are self-hosted and preloaded.
- **Validation on both sides**: forms are checked in the browser (red messages) and again on the server (Bean Validation) before any API call.

## Architecture

```
 browser ──► web/restaurante (Thymeleaf, :8081) ──RestClient──► back (REST API, :8082) ──► PostgreSQL + PostGIS (:5432)
                                                                     │
                                                                     ├─► Nominatim / Overpass (OpenStreetMap)
                                                                     └─► SMTP (password reset emails)
```

| Folder | What it is |
|---|---|
| [`back/`](back) | REST API: Spring Boot, Spring Security (JWT), Spring Data JPA, Flyway, springdoc (Swagger). |
| [`web/restaurante/`](web/restaurante) | Website: Spring Boot + Thymeleaf. Server-rendered pages, a little JavaScript for the maps (Leaflet). Talks to the API only through HTTP. |

Tech stack: Java 27, Spring Boot 4.2, Maven (wrapper included), PostgreSQL 17 with PostGIS (Docker), Leaflet, Lombok.

## Requirements

- JDK 27
- Docker (for the database)
- Optional: a Gmail account with an **app password** to send password-reset emails

## Getting started

> Each command block below starts from the **repository root** (the folder that contains `back/` and `web/`).
> If your terminal is somewhere else, for example inside `web/restaurante`, go back to the root first (`cd ../..`).

### 1. Start the database

```bash
cd back
docker compose up -d        # PostgreSQL + PostGIS in the "restaurantes-db" container
```

Data lives in the `dados-postgres` volume. `docker compose down` keeps it; `docker compose down -v` wipes it.

### 2. Configure the API

```bash
cd back
cp .env.example .env
```

Edit `back/.env`. It is listed in `.gitignore`, so it never leaves your machine.

| Variable | Required | Description |
|---|---|---|
| `ADMIN_EMAIL`, `ADMIN_SENHA`, `ADMIN_NOME` | yes | The admin account, created or updated at startup. Password of at least 12 characters. |
| `JWT_SEGREDO` | in production | Key that signs tokens, at least 32 characters (`openssl rand -base64 48`). If empty, a development key is used and the API logs a warning: that key is public (it is in the repository), so anyone could forge an admin token with it. |
| `JWT_EXPIRACAO` | no | How long a login lasts (default `7d`). |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | no | Database connection. The defaults match `compose.yaml`. |
| `CORS_ORIGENS` | no | Comma-separated origins allowed to call the API from a browser. The Thymeleaf website calls the API from its server and does not need to be listed. |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USUARIO`, `MAIL_SENHA`, `MAIL_REMETENTE` | no | SMTP settings. Without them, the reset link is printed in the API log instead of emailed. |
| `SERVER_PORT` | no | API port (default `8082`). |
| `FRONT_URL` | no | Website address used in email links (default `http://localhost:8081`). |

**Gmail:** turn on 2-step verification and create an app password at <https://myaccount.google.com/apppasswords>. Your normal Gmail password will not work.

### 3. Run the API

```bash
cd back
./mvnw spring-boot:run
```

Flyway creates the tables on first start. The API runs on <http://localhost:8082>. The interactive docs are at <http://localhost:8082/swagger-ui.html>.

### 4. Run the website

In another terminal:

```bash
cd web/restaurante
./mvnw spring-boot:run
```

Open <http://localhost:8081>, create an account and set your city. Restaurants for a new region appear after a few minutes, once the OpenStreetMap import finishes.

The website reads these environment variables (all optional):

| Variable | Default | Description |
|---|---|---|
| `API_URL` | `http://localhost:8082` | Where the API is, e.g. `API_URL=http://host:port ./mvnw spring-boot:run`. |
| `API_TIMEOUT_CONEXAO` | `5s` | Maximum time to connect to the API. |
| `API_TIMEOUT_RESPOSTA` | `60s` | Maximum time to wait for an API response. It is long because the admin OpenStreetMap lookup can take about 30 seconds. |

### Tests

```bash
(cd back && ./mvnw test)
(cd web/restaurante && ./mvnw test)
```

The unit tests need no database or network: business rules of the list, who may edit a restaurant, login throttling and timing, API parameter validation, CSRF protection, safe redirects, the rating form, profile photo processing and the review photo rules (only on "Já fui", at most 4, nothing saved if one file is not an image, resized without cropping) the restaurant's average rating (one decimal place, none when nobody has rated it) and likes and comments (no likes on "Quero ir", liking twice counts once, blank comments are refused, and who may delete a comment) and notifications (who gets notified on a comment, and nobody about their own actions) and the hidden admin account (left out of the people search, "not found" for others, still visible to the admin) and the IBGE city list (only names kept, each state fetched once, nothing cached when IBGE fails). The `contextLoads` test of `back/` starts the whole API, so it needs the database from step 1 running.

## Deploy (Render + Neon)

The app can run online for free: the database on [Neon](https://neon.com) (PostgreSQL) and the API and the website on [Render](https://render.com), each one in a Docker container. The files for this are already in the repository:

- `back/Dockerfile` and `web/restaurante/Dockerfile`: build the `.jar` with the Maven Wrapper and run it on Java 27 as a user without privileges, tuned for the 512 MB of Render's free plan.
- `render.yaml` (Blueprint): creates both services on Render. Each push to `main` redeploys only the service whose folder changed.
- `/actuator/health` on both apps: Render checks it to know the app is up. It only answers `{"status":"UP"}`.

### 1. Create the database on Neon

1. Create a free account and a project with **Postgres 17 or 18** (both were tested), region **AWS US East 1 (N. Virginia)**, the closest one to Render's `virginia` region.
2. Open **Connect**, keep **Connection pooling off** (direct connection: Flyway needs it) and note the host, the database, the user and the password. The API wants them as three variables:
   - `DB_URL` = `jdbc:postgresql://<host>/<database>?sslmode=require` (for example `jdbc:postgresql://ep-nome-123456.us-east-1.aws.neon.tech/neondb?sslmode=require`)
   - `DB_USER` = the user (for example `neondb_owner`)
   - `DB_PASSWORD` = the password

The tables are created by the Flyway migrations the first time the API starts. Neon supports the `unaccent` and `pg_trgm` extensions used by the search.

**Optional: copy your local data.** To start with the restaurants, accounts, reviews and photos you already have, copy the local database *before* the first deploy (once the API has run on Neon, the tables already exist and the copy fails).

1. In Neon's **SQL Editor**, create the two extensions the search uses:

   ```sql
   CREATE EXTENSION unaccent;
   CREATE EXTENSION pg_trgm;
   ```

2. On your computer, with the local database running, copy the `public` schema. Replace `<connection string>` with the `postgresql://…` string Neon shows under **Connect**:

   ```bash
   docker exec restaurantes-db pg_dump -U postgres -d restaurantes -n public --no-owner --no-acl -T spatial_ref_sys \
     | sed '/^CREATE SCHEMA public;$/d' \
     | docker run --rm -i postgres:18 psql "<connection string>" -q -v ON_ERROR_STOP=1
   ```

   Only the app's tables are copied. The local database runs on a PostGIS image, whose extra schemas and `spatial_ref_sys` table the app does not use, and the `sed` skips creating the `public` schema, which Neon already has. The Flyway history goes along, so the API starts with no migration to run.

### 2. Create the services on Render

1. Create a free account, connect it to GitHub and choose **New > Blueprint** with this repository. Render reads `render.yaml` and shows the two services, `mordida-api` and `mordida-web`.
2. Fill in the values it asks for (they stay only on Render, never in the repository):

| Service | Variable | Value |
|---|---|---|
| `mordida-api` | `DB_URL`, `DB_USER`, `DB_PASSWORD` | from Neon (step 1) |
| `mordida-api` | `ADMIN_EMAIL`, `ADMIN_SENHA` | the admin account (password with 12 or more characters). If you copied your local data, use the same `ADMIN_EMAIL` as in `back/.env`: with a different one, the API creates a second admin and the old one becomes a regular user that everyone can see |
| `mordida-api` | `FRONT_URL` | the website address, for example `https://mordida-web.onrender.com` |
| `mordida-web` | `API_URL` | the API address, for example `https://mordida-api.onrender.com` |

`JWT_SEGREDO` is generated by Render. If the addresses are not known yet, type a guess, and after the first deploy correct `FRONT_URL` and `API_URL` under **Environment** with the addresses shown at the top of each service. Saving restarts the service.

3. To send the "Esqueci minha senha" emails, add `MAIL_HOST`, `MAIL_PORT`, `MAIL_USUARIO`, `MAIL_SENHA` and `MAIL_REMETENTE` to `mordida-api` under **Environment** (see `back/.env.example`). Without them, the reset link only appears in the API log on Render.

The first build takes a few minutes. Then open the `mordida-web` address, on the computer or on the phone.

### What to expect on the free plan

- **It sleeps.** A free Render service stops after 15 minutes without visits and takes about a minute to wake up. Since the website and the API sleep separately, the first visit after a pause can take up to two minutes; the website waits up to 120 s for the API (`API_TIMEOUT_RESPOSTA`). The next visits are fast. Neon also pauses the database after 5 minutes, but it wakes in under a second.
- **Logins after a restart.** The website keeps sessions on its disk, which a free service loses when it sleeps or redeploys, so people may have to log in again. Photos are not lost: they are in the database.
- **Always on.** Render's paid instance (a few dollars a month per service) never sleeps. The same Dockerfiles also run on any server with Docker.
- **Limits.** Neon's free plan has a storage limit (about 1 GB per project), and Render's free plan has 750 hours a month per account, enough for the two services because they do not count hours while asleep.

### Settings used in production

These variables are already set by `render.yaml`. On your computer they keep their defaults, so nothing changes locally:

| Variable | Render | Local default | What it does |
|---|---|---|---|
| `PORT` | set by Render | 8082 / 8081 | port of each app (the API still prefers `SERVER_PORT`) |
| `DB_POOL` | 5 | 10 | how many database connections the API keeps open |
| `FORWARD_HEADERS` | `framework` | `none` | the website trusts the `X-Forwarded-*` headers of Render's HTTPS proxy |
| `COOKIE_SEGURO` | `true` | `false` | the session cookie is only sent over HTTPS |
| `API_TIMEOUT_RESPOSTA` | 120s | 60s | how long the website waits for the API |

## Working in VS Code

1. Open the repository root folder (`restaurantes/`).
2. Install the **Extension Pack for Java** and the **Spring Boot Extension Pack**. VS Code will then detect both Maven projects (`back` and `web/restaurante`).
3. Run each app from the **Spring Boot Dashboard**, or with the commands above in the integrated terminal (two terminals: one for the API, one for the website).
4. Lombok is used in both projects. The Java extension supports it out of the box; if you see errors about missing getters, run **Java: Clean Java Language Server Workspace**.

## Project layout

```
render.yaml                      # Render Blueprint: creates the API and the website (see Deploy)

back/
├── compose.yaml                 # database (Docker)
├── Dockerfile                   # API image for Render (see Deploy)
├── .env.example                 # template for back/.env (secrets, not committed)
└── src/main/
    ├── java/app/lista/restaurantes/
    │   ├── controller/          # REST endpoints
    │   ├── service/             # business rules, OSM importer, emails
    │   ├── entity/ repository/  # JPA entities and repositories
    │   ├── dto/                 # request/response records
    │   ├── security/            # JWT, Spring Security config, login throttling
    │   ├── exception/           # errors mapped to HTTP status codes
    │   ├── geo/                 # Nominatim and Overpass clients, distance math
    │   ├── admin/               # creates the admin account from .env
    │   └── config/              # async, CORS, OpenAPI
    └── resources/
        ├── application.yml
        └── db/migration/        # Flyway migrations V1..V12 (V8: accent-insensitive search, V9: profile photos, V10: review photos, V11: likes and comments, V12: notifications)

web/restaurante/
├── Dockerfile                   # website image for Render (see Deploy)
└── src/main/
    ├── java/web/restaurante/
    │   ├── controller/          # one controller per page
    │   ├── client/ApiClient     # every call to the API
    │   ├── client/CidadesIbge   # city names of each state, from IBGE (for the city suggestions)
    │   ├── form/                # form objects with validation rules
    │   ├── dto/                 # data received from the API
    │   ├── sessao/              # logged-in user (token, role, location) in the session
    │   └── config/              # login, admin and CSRF interceptors, API client timeouts
    └── resources/
        ├── templates/           # Thymeleaf pages; fragmentos.html holds shared pieces
        └── static/
            ├── css/estilo.css   # theme: colors, fonts, cards, animations
            ├── js/app.js        # maps, live search, filters without reload, star rating, validation
            ├── img/tipos.svg    # food-type icons (one <symbol> per type)
            ├── img/marca/       # logo in several sizes (header, login, app icons)
            ├── fonts/           # Inter and Plus Jakarta Sans (self-hosted, with licenses)
            ├── favicon.ico
            └── manifest.json    # web app name, colors and icons
    test/                        # unit tests (no database or network needed)
```

## API overview

| Method and path | Description |
|---|---|
| `POST /auth/registro`, `POST /auth/login` | Sign up and log in. Both return a JWT. |
| `POST /auth/esqueci-senha`, `POST /auth/redefinir-senha` | Request and complete a password reset. |
| `PUT /me/localizacao`, `PUT /me/localizacao/cidade` | Set location by coordinates or by city and state. |
| `GET /restaurantes?tipo&busca&lat&lng&raioKm` | List or search, optionally within a radius. |
| `GET /restaurantes/sugestoes?q&lat&lng&limite` | Up to 30 name suggestions for the search-as-you-type box, ignoring case and accents. Sorted by how well the name matches, then by distance when `lat`/`lng` are given. |
| `GET /restaurantes/{id}`, `POST /restaurantes`, `PUT/DELETE /restaurantes/{id}` | Details, create, edit, delete. Create and delete are admin only. |
| `GET /restaurantes/{id}/avaliacoes?pagina&tamanho` | Rating summary (average, count, how many gave each rating, how many want to go) and the "Já fui" reviews with their photos. Public; with a token, the reviews of people you follow come apart in `amigos` and yours are left out. |
| `GET/POST/PUT/DELETE /me/lista` | Your list items. |
| `GET /usuarios`, `/usuarios/{id}`, `/usuarios/{id}/lista` | Find people and see their lists. The admin account is left out of the search and answers 404 to anyone but the admin. |
| `GET /usuarios/todos` | Every regular user except you, followed ones first, with an `euSigo` flag. Needs a token. |
| `POST/DELETE /usuarios/{id}/seguir` | Follow and unfollow. |
| `POST /me/foto` (multipart, field `foto`), `DELETE /me/foto` | Upload or remove your profile photo. |
| `GET /usuarios/{id}/foto` | A user's profile photo (`image/jpeg`). |
| `GET /feed` | Activity of the people you follow. |
| `POST /me/lista/{id}/fotos` | Adds photos to one of your "Já fui" reviews (multipart, one or more `fotos` parts, up to 4 per review). |
| `DELETE /me/lista/{id}/fotos/{fotoId}` | Removes one of those photos. |
| `GET /avaliacoes/fotos/{fotoId}` | A review photo (`image/jpeg`). Public. |
| `GET /avaliacoes/{id}` | One "Já fui" review with its photos, likes and comment count. |
| `PUT/DELETE /avaliacoes/{id}/curtida` | Like and unlike. Repeating does nothing, so a double click is safe. |
| `GET/POST /avaliacoes/{id}/comentarios`, `DELETE /avaliacoes/{id}/comentarios/{comentarioId}` | List, write and delete comments. |
| `GET /me/notificacoes?pagina&tamanho`, `GET /me/notificacoes/nao-lidas`, `POST /me/notificacoes/lidas` | Your notifications, the unread count, and mark all as read. |
| `GET /admin/restaurantes/pesquisa?nome&endereco` | Admin only: looks up a restaurant on OpenStreetMap from its name and address. Saves nothing. |
| `/admin/usuarios`, `/admin/zonas`, `/admin/zonas/{id}/importar` | Admin only. |
| `GET /actuator/health` | Public. Answers `{"status":"UP"}` when the API is running; Render uses it as the health check. |

Public routes: `POST /auth/**`, `GET /restaurantes/**`, `GET /usuarios/**` (except `/usuarios/todos`), `GET /avaliacoes/fotos/**`, `GET /actuator/health` and the Swagger docs. Everything else needs an `Authorization: Bearer <token>` header. See Swagger for the full request and response formats.

## Security

- **Passwords**: stored as BCrypt hashes. After 5 wrong passwords for the same account within 15 minutes, its login is blocked until the window passes (HTTP 429). The counter is per account, not per IP, because the website calls the API from a single server. It lives in memory, so restarting the API resets it.
- **Account enumeration**: login takes the same time and gives the same message whether the email exists or not, and "forgot password" always answers the same.
- **Tokens**: the JWT stays on the website's server, inside the session; the browser only gets an `HttpOnly` session cookie. The session id changes at login (no session fixation).
- **CSRF**: every POST form of the website carries a random per-session token in a hidden `_csrf` field, added automatically to any `<form th:action>` (see `config/Csrf.java`). Requests without it are refused. Forms built by JavaScript read it from `<meta name="csrf">`. The `SameSite=Lax` cookie is a second barrier.
- **Permissions**: the API enforces every rule from the token. The website only hides buttons and returns 404 on pages a user cannot use. Only the admin creates restaurants, edits imported or authorless ones, and deletes. A regular user may edit only restaurants they created themselves (before creation became admin-only).
- **Redirects**: after login the app always opens the home page (Minha lista; Explore for the admin). The `depois` parameter of the location page only accepts paths on this site, never `//other-site`.
- **Uploads**: profile and review photos are decoded and re-encoded by the API, so a file that is not a real image is refused, whatever its extension, and metadata such as GPS location is dropped. Images over 40 megapixels are refused from their header, before decoding, so a huge image cannot exhaust memory. Each file may have up to 5 MB and a whole upload up to 21 MB (4 review photos). Only the owner of a review can add or remove its photos; a photo id from someone else's review answers 404.

## Troubleshooting

- **"Muitas tentativas de login erradas"**: 5 wrong passwords in 15 minutes block that account for the rest of the window. Wait, or restart the API to clear the counter.
- **Everyone was logged out**: this happens after changing `JWT_SEGREDO`, because tokens signed with the old key stop being valid. Just log in again.
- **"Formulário expirado"**: a form was sent without a valid CSRF token, usually from a tab left open after the session ended. Reload the page and try again.
- **API does not start: "ADMIN_SENHA precisa ter pelo menos 12 caracteres"**: use a longer admin password in `back/.env`.
- **Port already in use**: change it with `SERVER_PORT=...` (API) or start the website on another port. If you move the API, point the website to it with `API_URL`.
- **"Erro N: a resposta não veio da API"**: the website reached something that is not this API. Check that the API is running and that `API_URL` is right.
- **No restaurants after setting a city**: the import runs in the background, and the public Overpass servers are sometimes busy. Failed imports are retried every 30 minutes; the admin page shows their status.
- **"Avaliação salva, mas as fotos não"**: the review was saved, but the photos were refused (not an image, more than 4, or too large). The message says which; open the review again and pick other photos.
- **Review photos, likes, comments, notifications or the Amigos page do not load**: the website is newer than the API that is running. Restart the API so it applies the migrations (V10 to V12 create the tables) and gets the new routes.
- **Password reset email never arrives**: check the API log. Without SMTP settings the link is printed there. With Gmail, make sure `MAIL_SENHA` is an app password.

## Credits

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), available under the ODbL. City names come from [IBGE](https://servicodados.ibge.gov.br/api/docs/localidades). Maps rendered with [Leaflet](https://leafletjs.com/). Sample photos of the test accounts come from [Unsplash](https://unsplash.com/) and [randomuser.me](https://randomuser.me/); they live only in the local database. Fonts: [Inter](https://rsms.me/inter/) and [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans), both under the SIL Open Font License (copies in `web/restaurante/src/main/resources/static/fonts/`).
