# Smart Campus Integrated Management System

A full-stack campus operations platform with a responsive React dashboard and a Java 17+ Spring Boot REST API backed by MySQL.

## Highlights

- Manage students, faculty, courses, classrooms, laboratories, equipment, events, notifications, and resource bookings.
- Track dashboard statistics, reports, and booking availability.
- Use authenticated JSON APIs with validation, duplicate checks, and booking-conflict protection.
- Run locally with React, Vite, Spring Boot, JDBC, and MySQL.

## Technology

- **Frontend:** React 18, Vite, React Router, Recharts, Lucide
- **Backend:** Java 17+, Spring Boot, Spring JDBC, Maven
- **Database:** MySQL 8
- **API:** JSON REST endpoints under `/api`

## Run the dashboard

```sh
npm install
npm run dev
```

The dashboard connects to the Spring Boot API at `http://localhost:8080` by default. Register an account through the API or use an account configured in your own database. Do not use sample data or development accounts in a deployed environment. Browser local storage is used for workspace settings and only for the demo fallback when `VITE_API_BASE_URL` is explicitly left blank.

## Install prerequisites and run the backend (Windows / VS Code)

Open the project folder in VS Code and use a **PowerShell** terminal (`Terminal` > `New Terminal`). Install these prerequisites once:

1. **Java 17 or newer.** Install a JDK, not only a JRE. One option is the [Eclipse Temurin JDK 17 installer](https://adoptium.net/temurin/releases/?version=17). Reopen VS Code after installation, then verify:

   ```powershell
   java -version
   ```

2. **Maven 3.8 or newer.** Download and add Maven to the current terminal's `PATH` with these PowerShell commands (Maven 3.9.9):

   ```powershell
   $mavenVersion = '3.9.9'
   $archive = Join-Path $env:TEMP "apache-maven-$mavenVersion-bin.zip"
   $programs = Join-Path $env:LOCALAPPDATA 'Programs'
   New-Item -ItemType Directory -Force -Path $programs | Out-Null
   Invoke-WebRequest "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/binaries/apache-maven-$mavenVersion-bin.zip" -OutFile $archive
   Expand-Archive -LiteralPath $archive -DestinationPath $programs -Force
   $mavenHome = Join-Path $programs "apache-maven-$mavenVersion"
   $env:Path = "$mavenHome\bin;$env:Path"
   mvn -version
   ```

   The `PATH` change applies to this terminal. To use Maven in future terminals, add the printed `$mavenHome\bin` path to your Windows user `PATH`, or repeat the `$env:Path` command.

3. **MySQL Server 8.0.** Install the Windows server using the [MySQL Installer](https://dev.mysql.com/downloads/installer/). During setup, set a password for `root`, keep the default port `3306`, and configure the Windows service (`MySQL80`). Start the service from the Windows Services app if it is stopped. If using `Start-Service` below, run the terminal as Administrator.

### Import the database

The root-level `schema.sql` is a complete, backend-compatible schema and seed script. The existing `database.sql` is retained unchanged for compatibility; both scripts contain the same schema.

#### Import with MySQL Workbench

1. Start the `MySQL80` service and open MySQL Workbench.
2. Connect to your local MySQL instance on `localhost:3306`.
3. Choose **File > Open SQL Script** and open the project's `schema.sql`.
4. Click the lightning-bolt **Execute** button to run the script.
5. In the **SCHEMAS** panel, refresh the list and expand `smart_campus_db` > **Tables** to verify the tables were created.

The script creates and selects `smart_campus_db` automatically. It uses `CREATE ... IF NOT EXISTS` and `INSERT IGNORE`, so re-running it does not overwrite existing rows.

#### Import from the VS Code terminal

Change to the project root (the folder containing `schema.sql`), start MySQL if necessary, then import the schema. The command prompts for your MySQL root password:

```powershell
Start-Service MySQL80
$mysql = Join-Path $env:ProgramFiles 'MySQL\MySQL Server 8.0\bin\mysql.exe'
cmd.exe /c "`"$mysql`" --user=root --password < schema.sql"
```

`schema.sql` creates `smart_campus_db`, the 12 normalized tables, API support tables, constraints, indexes, and sample records. If MySQL was installed in a non-default directory, update `$mysql` to the installed `mysql.exe` path. The default JDBC URL also uses Connector/J's `createDatabaseIfNotExist=true`; the MySQL account must have permission to create the database if it does not exist.

### Build, test, and start the API

Still in the project root, run these commands in the same terminal. Replace the sample password with the one configured during MySQL installation:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/smart_campus_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:DB_USERNAME = 'root'
$securePassword = Read-Host 'Enter your local MySQL password' -AsSecureString
$passwordPointer = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
} finally {
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    $securePassword.Dispose()
}
$env:FRONTEND_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173'
Set-Location .\backend
mvn clean verify
mvn spring-boot:run
```

The application runs a `SELECT 1` database connection check during startup and stops with an actionable error if MySQL cannot be reached. Keep that terminal open while the API is running. In a **second** VS Code terminal, verify database readiness:

```powershell
Invoke-RestMethod http://localhost:8080/api/health
Invoke-RestMethod http://localhost:8080/api/db-test
```

The response must include `"status": "UP"` and `"database": "UP"`. HTTP `503` with `"status": "DOWN"` means the application cannot connect to MySQL; check that `MySQL80` is running, the database import succeeded, and the credentials above match your installation. `mvn clean verify` compiles the Java 17 code and runs the backend tests before starting the server.

### MySQL connection errors

- **Access denied (error 1045):** confirm `DB_USERNAME` is `root` and enter the same password configured for the local MySQL root account into the secure prompt. Do not put the password in source files or commit it.
- **Connection refused / communications link failure:** start the `MySQL80` Windows service and confirm port `3306` is listening.
- **Unknown database or permission denied while creating it:** the default JDBC URL requests `createDatabaseIfNotExist=true`; the MySQL account must have `CREATE DATABASE` permission. Import `schema.sql` as a MySQL administrator to create the tables and sample data.
- **No suitable driver:** retain the existing `mysql-connector-j` runtime dependency in `backend/pom.xml`, then rerun `mvn clean verify`.

### Run the React frontend

In a third VS Code terminal at the project root:

```powershell
npm install
npm run dev
```

The dashboard connects to `http://localhost:8080` by default. To use a different backend host or port, set `VITE_API_BASE_URL` in the project-root `.env.local` (copy `.env.example` as a starting point), then restart Vite. Set `FRONTEND_ORIGINS` to the comma-separated frontend origins when using a different host or port. Never use development database credentials in a deployed environment.

The SQL scripts contain local sample records. Seeded user rows have login disabled; register a new local account for testing. Do not add usable passwords or credentials to seed SQL or deploy sample accounts.

## GitHub and credential safety

- Keep `.env`, `.env.local`, `.env.*`, database passwords, private keys, and service-account credentials out of Git.
- The checked-in `.env.example` is a safe template containing only the local frontend API URL; copy it to `.env.local` for local overrides.
- `DB_PASSWORD` is read from the environment by Spring Boot. Do not replace it with a literal password in `application.properties`.
- Review staged files before committing with `git status` and `git diff --cached`.

## Google deployment preparation

The frontend is deployed to Firebase Hosting at [https://smart-campus-40b9a.web.app](https://smart-campus-40b9a.web.app). It was built with an empty `VITE_API_BASE_URL`, so it uses browser-local demo data and does not connect to Spring Boot or MySQL. No Cloud Run, Cloud SQL, Artifact Registry, or billing-enabled Google backend resources have been created.

### Prepared files and production settings

- `firebase.json` serves the Vite `dist` build and rewrites client-side routes to `index.html`.
- `backend/Dockerfile` builds and verifies the Spring Boot API, then runs the jar as a non-root user on Cloud Run's `PORT`.
- The MySQL Connector/J Cloud SQL socket factory dependency is available for a Cloud SQL MySQL connection. For Cloud Run, set `DB_URL` to `jdbc:mysql:///smart_campus_db?cloudSqlInstance=PROJECT_ID:REGION:INSTANCE_ID&socketFactory=com.google.cloud.sql.mysql.SocketFactory&cloudSqlRefreshStrategy=lazy`; set `DB_USERNAME` and `DB_PASSWORD` separately. Use a least-privilege application database user, not `root`. Give the Cloud Run service identity the Cloud SQL Client role and store the password in Secret Manager. The Cloud SQL Java Connector uses Application Default Credentials.
- Set `FRONTEND_ORIGINS` to the exact Firebase Hosting origin(s), and set `VITE_API_BASE_URL` to the deployed Cloud Run URL **before** building the frontend. Vite embeds this value at build time; it is not read from the browser's runtime environment.
- For the selected **free-only Firebase Hosting** option, leave `VITE_API_BASE_URL` empty. The hosted UI then uses its local browser demo storage; it will not connect to Spring Boot or MySQL.

### Current Google no-cost limits and billing risks

| Service | Current no-cost allowance | Important limitation |
| --- | --- | --- |
| Firebase Hosting | 10 GB stored and 10 GB/month data transfer | On the no-cost plan, deploying is blocked or the site is disabled after limits; upgrading to Blaze can charge for overages. |
| Cloud Run | Request-based free tier: 2 million requests/month, 360,000 GB-seconds memory, 180,000 vCPU-seconds, and 1 GB/month North American outbound transfer | Requires an active Google Cloud billing account. Usage above free limits is billed on a paid account. Scale-to-zero helps, but does not guarantee a zero bill. |
| Cloud Build | 2,500 build-minutes/month on `e2-standard-2` | Only that machine type is covered by the free allowance; additional usage can be billed. |
| Artifact Registry | 0.5 GB of storage/month | Storage beyond the allowance and some data transfer can be billed. |
| Cloud SQL for MySQL | No ongoing always-free MySQL instance | Google currently offers an optional 30-day Cloud SQL trial instance (8 vCPU, 64 GB RAM, 100 GB storage). It requires billing to be enabled; the instance stops after 30 days and is retained for a 90-day grace period. Public/cross-region data transfer and a final backup can incur charges. Trial instances have no SLA and are not recommended for production. |

Cloud Run's free allowance is not a spending cap. Google's free-tier quotas are calculated per billing account; overages on a paid billing account are billed. Firebase Hosting can remain on its no-cost plan, but that does not supply the application's MySQL database. A persistent, production MySQL backend on Google therefore needs an explicitly approved billing/trial decision or a separately selected database host.

### Future Google backend deployment

The Firebase Hosting frontend deployment is complete. Deploying the backend to Cloud Run and connecting it to Cloud SQL remains a separate, optional step that requires explicit billing approval. Cloud Run's free allowance is not a spending cap, and Cloud SQL does not have a permanent always-free MySQL instance. No Cloud Run, Cloud SQL, or Artifact Registry resources have been created.

## Oracle Cloud Always Free backend (prepared, not deployed)

The files below prepare a self-managed backend and MySQL deployment on an Oracle Cloud Always Free VM. No OCI account or VM has been created. Always Free availability depends on region and capacity; Oracle may reclaim sufficiently idle compute. Signup requires card verification, and paid resources or a Pay As You Go upgrade can incur charges. Use only resources explicitly labeled **Always Free**. See [Oracle Always Free resource limits](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) and [Oracle Cloud Free Tier terms](https://www.oracle.com/cloud/free/).

### Prepared OCI files

- `backend/compose.oci.yaml` starts MySQL 8, the Spring Boot API, and Caddy for automatic HTTPS.
- `backend/Caddyfile.oci.example` reverse-proxies HTTPS traffic to the API container.
- `backend/oci.env.example` contains placeholders only; it has no credentials.
- The Compose configuration imports the root `schema.sql` when initializing a new MySQL data volume. Existing volumes are not reinitialized.

### Deploy from an Ubuntu ARM64 VM

1. In OCI, create an **Always Free Eligible** Ampere A1 VM in your home region. Assign a public IP. Allow inbound SSH (`22`) only from your IP, and HTTP/HTTPS (`80`, `443`) for the Caddy proxy. Do not expose MySQL port `3306`. Configure DNS so the API domain points to the VM's public IP before starting Caddy.
2. Connect to the VM and install Docker:

   ```bash
   sudo apt-get update
   sudo apt-get install -y docker.io docker-compose-v2 git
   sudo systemctl enable --now docker
   sudo usermod -aG docker "$USER"
   newgrp docker
   ```

3. Clone the public repository and prepare a private environment file:

   ```bash
   git clone https://github.com/parashuramcr4-maker/smartcampus-.git
   cd smartcampus-
   cp backend/oci.env.example backend/.env.oci
   chmod 600 backend/.env.oci
   nano backend/.env.oci
   ```

   Replace `API_DOMAIN` with the DNS name pointing to the VM. Set unique, strong values for both password variables; do not commit `backend/.env.oci`.

4. Start the stack from the repository root:

   ```bash
   docker compose --env-file backend/.env.oci -f backend/compose.oci.yaml up -d --build
   ```

   MySQL data is stored in a named Docker volume. `docker compose down` preserves it; **do not** use `docker compose down -v` unless you intend to delete that volume and its database.

5. Check the API and database through the HTTPS domain:

   ```bash
   curl -fsS https://api.your-domain.example/api/health
   ```

   A healthy response reports `"status":"UP"` and `"database":"UP"`. Replace the example hostname with the `API_DOMAIN` value from your env file. MySQL remains private on the Docker network.

6. After the API health check passes, rebuild and redeploy the frontend from Windows PowerShell:

   ```powershell
   $env:VITE_API_BASE_URL = 'https://api.your-domain.example'
   npm run build
   npx --yes firebase-tools deploy --only hosting --project smart-campus-40b9a
   ```

   Use the same HTTPS API domain configured in OCI. Back up the database separately; the Docker volume protects against container replacement, not VM loss. This setup is intended for a demo and is not a managed or highly available production service.

## REST API

All responses and request bodies use JSON. Campus records are returned as flat objects with an `id`, matching the current React `moduleApi` contract.

| Module | Route |
| --- | --- |
| Students | `/api/students` |
| Faculty | `/api/faculty` |
| Courses | `/api/courses` |
| Classrooms | `/api/classrooms` |
| Laboratories | `/api/laboratories` |
| Equipment | `/api/equipment` |
| Campus events | `/api/events` |
| Resource bookings | `/api/bookings` |
| Notifications | `/api/notifications` |

Students and faculty are stored in their normalized MySQL tables. They support `GET` list, `GET /{id}`, `POST`, `PUT /{id}`, and `DELETE /{id}`; student search at `GET /api/students/search?name=chen` matches names, IDs, and email addresses. Student request fields are `name`, `studentId`, `email`, `course`, `year`, `status`, and optional `admissionDate`. Faculty fields are `name`, `email`, `department`, `role`, optional `employeeNumber` and `office`, and `status`. IDs are generated by the API; duplicate student numbers, faculty employee numbers, and emails return `409 Conflict`.

Courses, classrooms, laboratories, equipment, events, and notifications use the generic record API and support `GET` list, `GET /{id}`, `POST`, `PUT /{id}`, and `DELETE /{id}`.

Resource bookings use the normalized `resource_bookings` table:

| Method | Route | Purpose |
| --- | --- | --- |
| `GET` | `/api/bookings` | List bookings; optionally filter with `resourceType`, `resourceId`, `bookingDate`, `status`, and `userId` |
| `GET` | `/api/bookings/{id}` | View one booking |
| `GET` | `/api/bookings/resources` | List bookable classrooms, labs, seminar halls, and equipment |
| `POST` | `/api/bookings` | Create a pending booking |
| `PUT` | `/api/bookings/{id}` | Update a booking while it is pending |
| `DELETE` | `/api/bookings/{id}` | Delete a pending booking |
| `POST` | `/api/bookings/{id}/cancel` | Cancel a pending or approved booking |
| `POST` | `/api/bookings/{id}/approve` | Approve a pending booking |
| `POST` | `/api/bookings/{id}/reject` | Reject a pending booking |
| `GET` | `/api/bookings/availability` | Check a resource/time interval before booking |

Booking request fields are `resourceId`, `resourceType` (`CLASSROOM`, `LABORATORY`, `SEMINAR_HALL`, or `EQUIPMENT`), `bookingDate` (`YYYY-MM-DD`), `startTime`, `endTime` (`HH:mm`), and `purpose`. The authenticated user's ID is assigned by the API and returned as `userId`. Seminar halls use classroom records with the `SEMINAR_ROOM` or `AUDITORIUM` room type.

Booking creation, edits, approval, rejection, cancellation, and deletion run transactionally. A database guard-row lock serializes booking writes, and the selected resource row is locked while availability is checked; overlapping pending/approved bookings are rejected with `409 Conflict`. Adjacent time slots are allowed. Availability checks return an `available` boolean and explanatory message.

Authenticated users can register once for a campus event with `POST /api/events/{eventId}/register`; the event attendee count is updated transactionally.

### Authentication, dashboard, and reports

- `POST /api/auth/register` — create an account (`fullName`, `email`, and a password of at least 8 characters)
- `POST /api/auth/login` — authenticate with `email` and `password`
- `GET /api/auth/me` — return the authenticated account
- `POST /api/auth/logout` — revoke the current bearer token
- `GET /api/health` and `GET /api/db-test` — public database readiness checks; run `SELECT 1` and return HTTP 503 with `status: DOWN` when MySQL is unavailable
- `GET /api/dashboard` — live module totals and key campus counts
- `GET /api/reports?period=week|month|semester|year` — period-based record and booking totals
- `POST /api/reports/exports?period=month` — queue a report export; returns an export ID and status URL
- `GET /api/reports/exports/{id}` — poll export status
- `GET /api/reports/exports/{id}/file` — download the completed JSON report

Registration and login return an access token. Send it on all other `/api/**` requests:

```http
Authorization: Bearer <accessToken>
```

Passwords are stored as salted PBKDF2 hashes; only hashed, expiring bearer tokens are stored in the database. Configure token lifetime with `AUTH_TOKEN_TTL_HOURS`. The React app authenticates with the API, uses the bearer token for data operations, and loads module records, bookings, bookable resources, notifications, and dashboard/report statistics from MySQL. CRUD for classrooms, laboratories, and equipment also updates the normalized resources used by booking. Vite's default URL is `http://localhost:8080`; set `VITE_API_BASE_URL=` in `.env.local` only to use the offline local-storage demo mode.

### OOP and Java concepts demonstrated

- **Classes, objects, constructors, encapsulation:** `CampusRecord` and `CampusUser` define private state, initialize it through constructors, and expose controlled accessors.
- **Inheritance, abstraction, polymorphism, interfaces:** `AbstractCampusRecordService` implements the `CampusRecordService` abstraction; `DefaultCampusRecordService` inherits shared behavior and is injected through the interface. `CampusRecordRepository` likewise separates JDBC storage from service logic.
- **Packages:** controllers, services, repositories, models, DTOs, configuration, exceptions, and utilities are separated under `com.smartcampus`.
- **Exception handling:** domain exceptions are translated to consistent HTTP responses in `ApiExceptionHandler`.
- **Collections and generics:** services and repositories use typed `List`, `Map`, `Optional`, and `ConcurrentHashMap` values.
- **Lambda expressions, functional interfaces, streams:** JDBC `RowMapper` callbacks and asynchronous `Runnable` tasks use lambdas; dashboard/report aggregation uses streams and predicates.
- **File handling and multithreading:** report exports are serialized to JSON files by the managed `reportExportExecutor`; export jobs can be polled and downloaded.
- **Synchronization:** report job state uses `ConcurrentHashMap`; booking writes serialize through a transaction-held InnoDB guard-row lock and lock the selected resource row.
- **JDBC and CRUD:** `JdbcTemplate` repositories implement database reads, inserts, updates, and deletes; student, faculty, campus-record, and booking services expose those operations through REST controllers.

## Project structure

```text
.
├── src/                         React application and API client
├── backend/
│   ├── compose.oci.yaml        OCI self-managed deployment
│   ├── Caddyfile.oci.example   HTTPS reverse-proxy template
│   ├── oci.env.example         Safe environment template
│   ├── src/main/java/com/smartcampus/
│   │   ├── controller/          REST endpoints
│   │   ├── service/             Business logic
│   │   ├── repository/          JDBC persistence
│   │   ├── model/ dto/          Domain models and request/response types
│   │   ├── config/ exception/   Application configuration and API errors
│   │   └── util/                Shared utilities
│   └── src/main/resources/      Spring Boot configuration
├── schema.sql                   MySQL schema and sample data
├── database.sql                 Existing compatible schema script
├── package.json                 Frontend dependencies and scripts
└── README.md
```

The backend uses `JdbcTemplate` for module, user, and session persistence. `campus_records`, `auth_sessions`, and the `campus_*` guard/registration tables support the existing API alongside the normalized campus tables.
