The reason for few commit is because i create new repo when i want to upload   
to check all my commit (from start until my first commit in here), please check   
https://github.com/limlyang121/Research_Conference   



# MyProject
 Practicing Coding (Full Stack).


**To do:**
Enchance User Experience and Touch up Landing page and System UI   



**Technologies Used:**  
[Spring, React.js, PostGreSQL, RESTful API]  
Security:  
[Spring Security, Json Web Token, RBAC, Bcrypt]  
Server:  
[Google Cloud Console -Google Drive]  
Other:  
[DTO, Git, Maven]  
Hosting:
[VPS (Contabo), Docker Compose, Caddy, GitHub Actions, GitHub Container Registry]
Documentation:   
[Swagger]


Google Drive Link :  
https://shorturl.at/u9uNS  

**Install**  
1. Back end: needs JDK 17 and a database (see *Local development* below), then run ```./mvnw spring-boot:run```  
2. For React.js, Run   
```npm install``` lastly, run with  ```npm start```   
Run this line if material/ui is causing problem   
```npm config set legacy-peer-deps true``` then do   
```npm install``` lastly, run with  ```npm start```   


***Local development (back end)***   

1. Use **JDK 17**. Newer JDKs (23+) turn off annotation processing, so Lombok doesn't run and the build fails with hundreds of "cannot find symbol" errors. Point `JAVA_HOME` at a JDK 17 before running `mvnw`.
2. Copy `.env.example` to `.env` (git-ignored) and fill in the values (see *Configuration / secrets* below).
   For the local database use `DB_URL=jdbc:postgresql://localhost:5433/research`.
3. Start PostgreSQL in Docker from the project root: ```docker compose up -d``` (on Windows: ```wsl docker compose up -d```).
   It listens on port 5433, because a PostgreSQL installed on Windows usually already uses 5432.
   The first start creates the tables and demo data from `docker/db/01-schema.sql` and `docker/db/02-seed.sql`.
   To wipe it and load the demo data again: ```docker compose down -v``` then ```docker compose up -d```.
4. Run the API: ```./mvnw spring-boot:run``` (http://localhost:8080). API docs: http://localhost:8080/swagger-ui.html
5. Run the tests: ```./mvnw verify```. They use an in-memory H2 database and need no secrets and no Docker.

Demo accounts in the local database (password `1234` for all): `admin`, `author`, `reviewer`, `conference`, and `reviewer2` to `reviewer6`.   
The demo papers' PDFs are in the project owner's Google Drive, so reading or downloading them only works with the owner's Google credentials.   

***Configuration / secrets***   

No credentials are stored in the repository. They are read from environment variables (locally from `.env`):   

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL. Local Docker database: `jdbc:postgresql://localhost:5433/research` |
| `DB_USERNAME` / `DB_PASSWORD` | Database login. `docker-compose.yml` also uses them to create the local database |
| `JWT_SECRET` | Base64 key for signing JWTs (`openssl rand -base64 48`) |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | OAuth client from Google Cloud Console (Drive API) |
| `GOOGLE_REFRESH_TOKEN` | Refresh token for the Google account whose Drive stores the PDFs. When set, the service-account settings below are ignored |
| `GOOGLE_DRIVE_FOLDER_ID` | Optional. Folder for uploads. Leave empty and the app creates a "ResearchConference" folder in My Drive |
| `GOOGLE_SERVICE_ACCOUNT_JSON` / `GOOGLE_SERVICE_ACCOUNT_FILE` | Older alternative to OAuth: a service-account key, as JSON in a variable or as a file (default `file:secrets/serviceAccount.json`). Only works with old service accounts or Shared Drives |
| `PORT` | Optional. HTTP port, default 8080 |

***Deployment***   

The API runs on a VPS in Docker, with Caddy in front for HTTPS.   

1. Every push to `main` runs **CI** (`.github/workflows/ci.yml`): build and all tests.
2. When CI passes, **Deploy** (`.github/workflows/deploy.yml`) builds the Docker image, pushes it to `ghcr.io/limlyang121/back-end-research:main`,
   then over SSH writes the server's `.env` from the GitHub secrets and restarts the containers (`docker compose up -d conference-db conference-api`).

GitHub secrets the deploy needs: `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`,
`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REFRESH_TOKEN`, `GOOGLE_DRIVE_FOLDER_ID`.   
The server's `.env` is rewritten on every deploy, so change secrets in GitHub, not on the server.
`DB_URL` is not one of them: the compose file on the server points it at the `conference-db` container.   
Caddy doesn't need a restart after a deploy, only after its own configuration changes.   

***Roles and permissions***   

Role rules are in `Security/WebSecurityConfig.java` (the `@PreAuthorize` annotations on controllers are **not** active).
Ownership checks are in the services and use the user ID from the login token, never an ID from the request body.   

- **Admin**: manage users and roles. The demo accounts (user IDs 1–4) can't be updated, deactivated, deleted or have their password reset. Updating a user never changes the password; use reset password for that.
- **Author**: upload papers; edit and delete only their own papers; read the reviews of their own papers.
- **Reviewer**: bid on papers, withdraw their own bids, hide papers; write a review only for their own accepted bid, and edit only their own reviews.
- **Conference**: accept, reject, cancel or remove bids; read all reviews of a paper; close bidding and accept or reject a paper once it has at least 5 reviews.
- **Any logged-in user**: read the role list and their own profile.

The API never returns password hashes.   



to change to Local Back-end, just switch the url in the ```AxiosUrl.js```   
![image](https://user-images.githubusercontent.com/103249985/236638817-7d4d666b-bbc0-47a7-b2a8-c5f2d415f0a6.png)   

