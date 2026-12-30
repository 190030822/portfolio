# portfolio-karthik

A customizable portfolio with a React/Vite frontend and a Spring Boot API. Public visitors can browse the portfolio, download the resume, and follow social profiles; authenticated admins can edit the page widgets, manage projects and skills, and replace the resume or profile photo.

## Requirements

- Node.js 18+
- Java 17+
- Maven 3.6+

## Run locally

1. Start the API:

   ```powershell
   cd backend
   $env:PORTFOLIO_ADMIN_USERNAME = "admin"
   $env:PORTFOLIO_ADMIN_PASSWORD = "choose-a-local-password"
   mvn spring-boot:run
   ```

2. In another terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

3. Open the Vite URL (usually `http://localhost:5173`) and use **Admin login** with the credentials configured for the API.

The API seeds sample portfolio content on its first start and stores it in a local H2 file at `backend/data/portfolio`. The default admin account is `admin` / `change-me-now` for local preview only; set both environment variables before exposing or deploying the API. Admin credentials are not persisted by the frontend.
For a frontend running on a different origin, set `PORTFOLIO_FRONTEND_ORIGINS` to a comma-separated list of allowed origins. Vite’s API proxy target can be overridden with `PORTFOLIO_API_PROXY`.

## Free deployment: Render + Neon

The repository includes a Render Blueprint (`render.yaml`) for a static React site and a Spring Boot Docker web service. The API can use Neon PostgreSQL in production while local development continues to use the file-based H2 database.

1. Push this project to a GitHub repository and create a Neon PostgreSQL project.
2. In Render, create a Blueprint from that repository. Set the API service's `SPRING_DATASOURCE_URL` to Neon's JDBC connection URL (include `sslmode=require`), and set its database username/password from Neon. Do not commit these values.
3. Set `PORTFOLIO_ADMIN_USERNAME` and a long, unique `PORTFOLIO_ADMIN_PASSWORD` in Render. The Blueprint configures the static site's API host and the expected frontend CORS origin; adjust `PORTFOLIO_FRONTEND_ORIGINS` if Render assigns a different static-site URL.
4. The Render profile exposes only `/actuator/health` for health checks. The React site is published from `frontend/dist`; the backend binds to Render's `PORT`.

The free Render API service sleeps after inactivity and can take about a minute to wake. Neon Free also scales its database compute to zero when idle, so the first API request after inactivity can be slower. This is suitable for a low-traffic portfolio, not a zero-downtime service. Check current provider quotas before deployment.

**Existing H2 data is not automatically copied to Neon.** The Render service disables demo seeding so it will not silently populate the production database with sample content. To migrate the existing portfolio:

1. Stop the local backend so H2 can be read consistently, and keep a separate backup of `backend/data/portfolio`.
2. In a PowerShell terminal opened in `backend`, set the target Neon URL, username, password, and admin credentials as environment variables (use the same values you will configure in Render):

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "render"
   $env:SPRING_MAIN_WEB_APPLICATION_TYPE = "none"
   $env:SPRING_DATASOURCE_URL = "jdbc:postgresql://<neon-host>/<database>?sslmode=require"
   $env:SPRING_DATASOURCE_USERNAME = "<neon-username>"
   $env:SPRING_DATASOURCE_PASSWORD = "<neon-password>"
   $env:PORTFOLIO_ADMIN_USERNAME = "<admin-username>"
   $env:PORTFOLIO_ADMIN_PASSWORD = "<strong-admin-password>"
   $env:PORTFOLIO_FRONTEND_ORIGINS = "https://portfolio-frontend.onrender.com"
   $env:PORTFOLIO_SEED_ENABLED = "false"
   $env:PORTFOLIO_MIGRATION_ENABLED = "true"
   $env:PORTFOLIO_MIGRATION_SOURCE_URL = "jdbc:h2:file:./data/portfolio;IFEXISTS=TRUE;DB_CLOSE_ON_EXIT=FALSE"
   ```

   Do not paste these credentials into source files or commit them.
3. Run `mvn spring-boot:run`. The one-time runner copies settings, projects, skills, resume, and profile photo to Neon in one transaction. It refuses to run if Neon already contains portfolio data.
4. Verify the public site and uploaded files on Neon before switching visitors to the deployed frontend. Keep the H2 backup until verification is complete.

The migration runner creates the target schema through Hibernate before copying the records. After the production schema is established, move schema changes to versioned database migrations and use schema validation instead of automatic updates.

Hibernate is configured to create/update the schema on the initial Neon deployment. Once the production schema is established, move schema changes to versioned database migrations and use schema validation instead of automatic updates.

## API outline

- `GET /api/portfolio` — public portfolio data
- `GET /api/portfolio/resume` — download the current resume PDF
- `GET /api/portfolio/profile-photo` — retrieve the current profile photo
- `GET /api/admin/session` — verify admin credentials
- `PUT /api/admin/settings` — update the hero, about, contact, and social profile links
- `POST`, `PUT`, `DELETE /api/admin/projects[/{id}]` — manage projects
- Project data includes an optional separate `repositoryUrl` for its GitHub repository
- `POST`, `DELETE /api/admin/skills[/{id}]` — manage skills
- `PUT /api/admin/resume` — replace the resume PDF (multipart form field named `file`, maximum 10 MB)
- `PUT /api/admin/profile-photo` — replace the profile photo (multipart form field named `file`, JPG or PNG, maximum 5 MB)

Admin endpoints use HTTP Basic authentication and require the `ADMIN` role. The resume PDF and uploaded profile photo are stored in the configured database. H2 is intended for local development; production uses Neon PostgreSQL and HTTPS.
