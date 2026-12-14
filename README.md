# DevConnect API — Group C (Lab 01)

Spring Boot REST API for the **Developer** and **Project** modules, built with Spring Data JPA, PostgreSQL, and request/response DTO boundaries.

## Group Info
- **Group:** Group C
- **Starter Repository:** `github.com/ayushsharmasst/DevConnectGroupC`

## Setup & Database Instructions

1. **Prerequisites:** Java 17+, Maven (or `./mvnw`), and PostgreSQL running locally.
2. **Create the local PostgreSQL database and user:**
   ```sql
   CREATE USER devconnect_c WITH PASSWORD '<your-password>';
   CREATE DATABASE devconnectc OWNER devconnect_c;
   ```
3. **Configure credentials (do not commit passwords):**
   Option A — Create `src/main/resources/application-local.properties` (already in `.gitignore`):
   ```properties
   spring.datasource.password=<your-password>
   ```
   Option B — Pass environment variables:
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectc
   export DB_USERNAME=devconnect_c
   export DB_PASSWORD=<your-password>
   ```
4. **Run the application:**
   ```bash
   ./mvnw spring-boot:run
   ```
   The server starts on `http://localhost:8080`.

---

## Endpoints

### Health
| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/health` | Basic health check |
| `GET` | `/api/v1/status` | Service metadata and timestamp |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|--------|------|-------------|--------------|
| `POST` | `/api/v1/developers` | Create a developer profile | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill (case-insensitive) | `200 OK` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement update of a developer | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of a developer | `200 OK`, `404 Not Found`, `409 Conflict` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|--------|------|-------------|--------------|
| `POST` | `/api/v1/projects` | Create a project | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown owner/member), `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{projectId}` | Retrieve project by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by skill or tech stack (case-insensitive) | `200 OK` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Retrieve projects owned by or joined by a developer | `200 OK`, `404 Not Found` (unknown developer) |
| `PUT` | `/api/v1/projects/{projectId}` | Full replacement update of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of a project | `200 OK`, `404 Not Found`, `409 Conflict` |

---

## Request / Response DTO Contracts

### Developer DTOs
- **Create (`CreateDeveloperRequest`) / Full Update (`UpdateDeveloperRequest`):**
  - `name` (String, required)
  - `phoneNumber` (String, required, unique)
  - `email` (String, required, unique)
  - `bio` (String, required)
  - `city` (String, optional)
  - `skills` (`List<String>`, optional — resolved to `Skill` entities)
  - `yearsOfExperience` (Double, optional)
  - `githubUrl` (String, optional)
  - `linkedInUrl` (String, optional)
- **Partial Update (`PatchDeveloperRequest`):**
  - All fields optional. Omitted or `null` fields leave existing values unchanged. Passing a non-null `skills` list (including `[]`) replaces the skill list.
- **Response (`DeveloperResponse`):**
  - `id`, `name`, `phoneNumber`, `email`, `bio`, `city`, `skills` (`List<String>`), `linkedInUrl`, `githubUrl`, `yearsOfExperience`, `createdAt`, `updatedAt`, `ownedProjects` (bounded `ProjectSummary`: `projectId`, `projectTitle`).

### Project DTOs
- **Create (`CreateProjectRequest`) / Full Update (`UpdateProjectRequest`):**
  - `projectTitle` (String, required, unique case-insensitively)
  - `projectDescription` (String, required)
  - `skills` (`List<String>`, optional)
  - `techStack` (`List<String>`, optional — resolved to `Skill` entities)
  - `ownerId` (Long, required — resolved to `Developer`)
  - `gitHubUrl` (String, optional)
  - `memberIds` (`List<Long>`, optional — resolved to `Developer` and synced to `ProjectMember` records)
- **Partial Update (`PatchProjectRequest`):**
  - All fields optional. Omitted or `null` fields leave existing values unchanged. Collection fields (`skills`, `techStack`, `memberIds`) are replaced when non-null and untouched when `null`.
- **Response (`ProjectResponse`):**
  - `projectId`, `projectTitle`, `projectDescription`, `skills`, `techStack`, `owner` (bounded `DeveloperSummary`: `id`, `name`, `email`), `members` (bounded `ProjectMemberSummary`: `developerId`, `developerName`, `role`, `joinedAt`), `memberIds`, `gitHubUrl`, `projectCreatedAt`.

---

## Verification & Postman Collection
- Import `DevConnect.postman_collection.json` into Postman to test all endpoints.
- Verified locally against PostgreSQL:
  - `./mvnw test` (`DevConnectApplicationTests#contextLoads`) passed.
  - End-to-end HTTP verification for Developer & Project create, get by ID, list, PUT, PATCH (confirming untouched fields remain unchanged and `createdAt`/`projectCreatedAt` are preserved), matching/nonmatching skill search, projects by developer ID, 404 on unknown IDs, 409 on duplicate email/phone/title, and persistence across application restart.
