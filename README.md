# Lista de Restaurantes

A social app for keeping track of restaurants: mark the places you **have been** ("Já fui") or **want to go** ("Quero ir"), rate them, follow friends and see what they are marking in a feed. Restaurants near you are imported automatically from OpenStreetMap and shown on a map.

> The user interface is in Brazilian Portuguese.

## Features

- **Accounts**: sign up, log in (JWT), and reset a forgotten password by email (single-use link, valid for 30 minutes).
- **Your list**: type the name of a place to find it and add it as *Já fui* (with rating, comment and visit date) or *Quero ir*. Regular users do not create restaurants; they pick from the ones in the app.
- **Explore**: search restaurants by name and filter by food type using icon chips (pizza, sushi, beer, ...).
- **Map**: full-screen map with drop-shaped pins showing the food-type icon, colored by status. Search and filters run in the browser, with no page reload.
- **Location by radius**: each user sets their city (or browser geolocation), and the app shows restaurants within 20 km. Coordinates are stored rounded to about 1 km for privacy.
- **OpenStreetMap import**: when a user is in a region with no data yet, the API imports the 50 best-known restaurants of that area in the background. It uses Overpass, ranks results by how complete their OSM data is, and retries on failure.
- **Social**: follow other users, see their lists and a feed of their activity.
- **Admin**: one admin account, defined in a local `.env` file. Only the admin registers restaurants: they type the name and address, and the app looks up the rest on OpenStreetMap (location, food type, Instagram) and fills the form for review. The admin can also delete users and restaurants and see or re-run imports.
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

> All commands below start from the **repository root** (the folder that contains `back/` and `web/`).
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
| `JWT_SEGREDO` | in production | Key that signs tokens, at least 32 characters (`openssl rand -base64 48`). A development default is used if empty. |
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

If the API is on another address, start the website with `API_URL=http://host:port ./mvnw spring-boot:run`.

### Tests

```bash
cd back && ./mvnw test
cd web/restaurante && ./mvnw test
```

## Working in VS Code

1. Open the repository root folder (`restaurantes/`).
2. Install the **Extension Pack for Java** and the **Spring Boot Extension Pack**. VS Code will then detect both Maven projects (`back` and `web/restaurante`).
3. Run each app from the **Spring Boot Dashboard**, or with the commands above in the integrated terminal (two terminals: one for the API, one for the website).
4. Lombok is used in both projects. The Java extension supports it out of the box; if you see errors about missing getters, run **Java: Clean Java Language Server Workspace**.

## Project layout

```
back/
├── compose.yaml                 # database (Docker)
├── .env.example                 # template for back/.env (secrets, not committed)
└── src/main/
    ├── java/app/lista/restaurantes/
    │   ├── controller/          # REST endpoints
    │   ├── service/             # business rules, OSM importer, emails
    │   ├── entity/ repository/  # JPA entities and repositories
    │   ├── dto/                 # request/response records
    │   ├── security/            # JWT, Spring Security config
    │   ├── geo/                 # Nominatim and Overpass clients, distance math
    │   ├── admin/               # creates the admin account from .env
    │   └── config/              # async, CORS, OpenAPI
    └── resources/
        ├── application.yml
        └── db/migration/        # Flyway migrations V1..V7

web/restaurante/
└── src/main/
    ├── java/web/restaurante/
    │   ├── controller/          # one controller per page
    │   ├── client/ApiClient     # every call to the API
    │   ├── form/                # form objects with validation rules
    │   ├── dto/                 # data received from the API
    │   ├── sessao/              # logged-in user (token, role, location) in the session
    │   └── config/              # login and admin interceptors
    └── resources/
        ├── templates/           # Thymeleaf pages; fragmentos.html holds shared pieces
        └── static/
            ├── css/estilo.css   # black-and-red theme
            ├── js/app.js        # maps, filters, client-side validation
            └── img/tipos.svg    # food-type icons (one <symbol> per type)
```

## API overview

| Method and path | Description |
|---|---|
| `POST /auth/registro`, `POST /auth/login` | Sign up and log in. Both return a JWT. |
| `POST /auth/esqueci-senha`, `POST /auth/redefinir-senha` | Request and complete a password reset. |
| `PUT /me/localizacao`, `PUT /me/localizacao/cidade` | Set location by coordinates or by city and state. |
| `GET /restaurantes?tipo&busca&lat&lng&raioKm` | List or search, optionally within a radius. |
| `GET /restaurantes/{id}`, `POST /restaurantes`, `PUT/DELETE /restaurantes/{id}` | Details, create, edit, delete. Create and delete are admin only. |
| `GET/POST/PUT/DELETE /me/lista` | Your list items. |
| `GET /usuarios`, `/usuarios/{id}`, `/usuarios/{id}/lista` | Find people and see their lists. |
| `POST/DELETE /usuarios/{id}/seguir` | Follow and unfollow. |
| `GET /feed` | Activity of the people you follow. |
| `GET /admin/restaurantes/pesquisa?nome&endereco` | Admin only: looks up a restaurant on OpenStreetMap from its name and address. Saves nothing. |
| `/admin/usuarios`, `/admin/zonas`, `/admin/zonas/{id}/importar` | Admin only. |

Public routes: `POST /auth/**`, `GET /restaurantes/**`, `GET /usuarios/**` and the Swagger docs. Everything else needs an `Authorization: Bearer <token>` header. See Swagger for the full request and response formats.

## Troubleshooting

- **Port already in use**: change it with `SERVER_PORT=...` (API) or start the website on another port. If you move the API, point the website to it with `API_URL`.
- **"Erro N: a resposta não veio da API"**: the website reached something that is not this API. Check that the API is running and that `API_URL` is right.
- **No restaurants after setting a city**: the import runs in the background, and the public Overpass servers are sometimes busy. Failed imports are retried every 30 minutes; the admin page shows their status.
- **Password reset email never arrives**: check the API log. Without SMTP settings the link is printed there. With Gmail, make sure `MAIL_SENHA` is an app password.

## Credits

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), available under the ODbL. Maps rendered with [Leaflet](https://leafletjs.com/).
