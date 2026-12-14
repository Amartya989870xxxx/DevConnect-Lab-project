# DevConnect API — Group C (Lab 01)

Spring Boot REST API for the **Developer** and **Project** modules, built with Spring Data JPA, PostgreSQL, and request/response DTO boundaries.

## Group Info
- **Group:** Group C
- **Starter Repository:** `github.com/ayushsharmasst/DevConnectGroupC`
- **Submitted Repository:** `github.com/Amartya989870xxxx/DevConnect-Lab-project`

---

## Setup & Database Instructions

1. **Prerequisites:** Java 17+, Maven (or `./mvnw`), and PostgreSQL running locally.
2. **Create the local PostgreSQL database and user:**
   ```sql
   CREATE USER devconnect_c WITH PASSWORD '<your-password>';
   CREATE DATABASE devconnectc OWNER devconnect_c;
   ```
3. **Configure credentials (do not commit passwords):**
   - **Option A:** Create `src/main/resources/application-local.properties` (already in `.gitignore`):
     ```properties
     spring.datasource.password=<your-password>
     ```
   - **Option B:** Pass environment variables:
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

## System Architecture & Request Flow

### 1. Layered Architecture
```mermaid
flowchart TD
    Client["Client (Postman / HTTP)"] --> Controllers["Controller Layer<br/>DeveloperController, ProjectController, HealthController"]
    Controllers -->|"Request / Response DTOs"| Services["Service Layer<br/>DeveloperServiceImpl, ProjectServiceImpl, SkillResolver"]
    Services -->|"JPA Entities"| Repos["Repository Layer<br/>DeveloperRepository, ProjectRepository, SkillRepository, ProjectMemberRepository"]
    Repos -->|"Hibernate ORM / SQL"| DB[("PostgreSQL Database<br/>devconnectc")]
```

### 2. End-to-End Request Flow (HTTP Request to Database and Back)
```mermaid
sequenceDiagram
    participant C as Client (Postman)
    participant Ctrl as Controller (REST API Boundary)
    participant Svc as Service (@Transactional)
    participant Res as SkillResolver / Repositories
    participant DB as PostgreSQL

    C->>Ctrl: HTTP POST / PUT / PATCH / GET (Request DTO or Path/Query)
    Ctrl->>Svc: Delegate with Request DTO / ID / skill param
    Svc->>Res: Validate uniqueness (email, phone, title) & resolve IDs (ownerId, memberIds, skills)
    Res->>DB: Derived queries / JPQL / JpaRepository calls
    DB-->>Res: Existing entities or empty Optional
    Svc->>Svc: Map DTO fields onto Entity (preserve id & createdAt on updates)
    Svc->>DB: repository.save(entity)
    DB-->>Svc: Saved Entity
    Svc->>Svc: Map Entity -> Response DTO (bounded summaries, no entity graphs)
    Svc-->>Ctrl: Response DTO (or 404 / 409 ResponseStatusException)
    Ctrl-->>C: HTTP Status (201 / 200 / 404 / 409) + JSON Response DTO
```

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

## Codebase Overview (File-by-File)

### Models (`src/main/java/com/devconnect/DevConnect/model/`)
- `Developer.java`: JPA entity for the `developers` table with `@ManyToMany` `skills`, `@OneToMany` `ownedProjects` & `joinedProjects`, and `@PrePersist`/`@PreUpdate` timestamps.
- `Project.java`: JPA entity for the `projects` table with `@ManyToOne` `projectOwner`, `@OneToMany` `members`, `@ManyToMany` `techStack`, `@ElementCollection` `skills` & `memberIds`, and `@PrePersist` `projectCreatedAt`.
- `Skill.java`: JPA entity for the `skills` table (`id`, unique `name`, `category`) with constructors and getters/setters.
- `ProjectMember.java`: Join entity for `project_members` linking a `Developer` and `Project` with a `ProjectMemberRole` and `joinedAt` timestamp.
- `ProjectMemberRole.java`: Enum defining member roles (`ADMIN`, `MENTOR`, `MEMBER`).

### DTOs (`src/main/java/com/devconnect/DevConnect/dto/`)
- `developer/CreateDeveloperRequest.java`: Input contract for `POST /api/v1/developers`.
- `developer/UpdateDeveloperRequest.java`: Full-replacement input contract for `PUT /api/v1/developers/{id}`.
- `developer/PatchDeveloperRequest.java`: Partial-update input contract for `PATCH /api/v1/developers/{id}` with documented `null` handling.
- `developer/DeveloperResponse.java`: Output contract for Developer endpoints with skill names and bounded `ProjectSummary` items.
- `project/CreateProjectRequest.java`: Input contract for `POST /api/v1/projects`.
- `project/UpdateProjectRequest.java`: Full-replacement input contract for `PUT /api/v1/projects/{projectId}`.
- `project/PatchProjectRequest.java`: Partial-update input contract for `PATCH /api/v1/projects/{projectId}` with documented `null` handling.
- `project/ProjectResponse.java`: Output contract for Project endpoints with bounded `DeveloperSummary` and `ProjectMemberSummary` items.

### Repositories (`src/main/java/com/devconnect/DevConnect/repository/`)
- `DeveloperRepository.java`: Extends `JpaRepository<Developer, Long>`; adds `findByEmail`, `findByPhoneNumber`, and custom JPQL `getDeveloperBySkill` (`LOWER(s.name) = LOWER(:skill)` with `DISTINCT`).
- `ProjectRepository.java`: Extends `JpaRepository<Project, Long>`; adds `findByProjectTitleIgnoreCase`, custom JPQL `findBySkill` (searching both `skills` and `techStack`), and `findByDeveloperId` (matching `projectOwner` or `members`).
- `SkillRepository.java`: Extends `JpaRepository<Skill, Long>`; adds `findByNameIgnoreCase` to reuse existing skills.
- `ProjectMemberRepository.java`: Extends `JpaRepository<ProjectMember, Long>` for managing `ProjectMember` rows during project updates.

### Services (`src/main/java/com/devconnect/DevConnect/service/`)
- `DeveloperService.java`: Service interface defining DTO-based operations for Developers.
- `ProjectService.java`: Service interface defining DTO-based operations for Projects.
- `impl/SkillResolver.java`: Helper component that deduplicates skill names case-insensitively and resolves or creates `Skill` entities.
- `impl/DeveloperServiceImpl.java`: Implements Developer CRUD, skill search, email/phone uniqueness checks, and Entity ↔ DTO mapping inside `@Transactional` boundaries.
- `impl/ProjectServiceImpl.java`: Implements Project CRUD, skill & developer-ID queries, owner/member resolution, title uniqueness checks, and Entity ↔ DTO mapping inside `@Transactional` boundaries.

### Controllers (`src/main/java/com/devconnect/DevConnect/controller/`)
- `DeveloperController.java`: Exposes `/api/v1/developers` REST endpoints, binds path/query/body inputs, and delegates to `DeveloperService` using DTOs.
- `ProjectController.java`: Exposes `/api/v1/projects` REST endpoints, binds path/query/body inputs, and delegates to `ProjectService` using DTOs.
- `HealthController.java`: Existing `/health` and `/api/v1/status` endpoints.

---

## What Was Implemented Separately from the Instructor Starter Code (Lab 01)

The Group C starter repository provided the base Spring Boot setup, `HealthController`, entity classes (`Developer`, `Project`, `ProjectMember`, `ProjectMemberRole`, `Skill`), `DeveloperRepository`, a partial `CreateDeveloperRequest`, and stubbed/in-memory `DeveloperServiceImpl` & `ProjectServiceImpl`.

### Additions & Fixes Implemented
1. **Completed & Fixed Entity Models:**
   - **Added constructors & getters/setters to `Skill.java`** (starter had none, so `Skill` names could not be read or written).
   - **Fixed `Developer.setSkills(...)`** (starter had `if (skills == null) { this.skills = skills; }`, which ignored non-null skill lists).
   - **Fixed `Project.java`:** Marked `projectCreatedAt` as `updatable = false` so creation time is preserved on `PUT`/`PATCH`, and changed `memberIds` `@CollectionTable(name = "project_members")` to `project_member_ids` to stop it from colliding with `ProjectMember`'s `project_members` table.
2. **Designed Full DTO Layer (`dto/developer` & `dto/project`):**
   - Updated `CreateDeveloperRequest` (added `phoneNumber`, `city`, `skills`, `Double yearsOfExperience` to match `Developer`'s non-null DB columns) and created `UpdateDeveloperRequest`, `PatchDeveloperRequest`, `DeveloperResponse`, plus all 4 Project DTOs (`CreateProjectRequest`, `UpdateProjectRequest`, `PatchProjectRequest`, `ProjectResponse`).
   - **System impact & why:** Removed persistence entities from controller boundaries, prevented clients from modifying server-controlled IDs/timestamps, and eliminated circular JSON serialization (`Developer` ↔ `Project`) via bounded summary DTOs.
3. **Completed Repositories & Fixed JPQL Queries:**
   - Fixed `DeveloperRepository.getDeveloperBySkill` from `LOWER(s)` to `LOWER(s.name)` because `d.skills` is a `List<Skill>` entity relation.
   - Created `SkillRepository`, `ProjectRepository` (with `findBySkill` and `findByDeveloperId` using `DISTINCT` + `LEFT JOIN`), and `ProjectMemberRepository`.
4. **Replaced In-Memory Stubs with JPA Service Logic:**
   - Removed leftover `ConcurrentHashMap` / `AtomicLong` stubs from `DeveloperServiceImpl` and `ProjectServiceImpl`.
   - Added `SkillResolver`, `@Transactional` boundaries (preventing `LazyInitializationException`), duplicate conflict checks (`409 Conflict`), and `ownerId`/`memberIds` resolution (`404 Not Found` when missing).
5. **Secured Local Database Config:**
   - Removed the hardcoded DB password from `application.properties`, added `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}` placeholders + `optional:classpath:application-local.properties`, and gitignored `application-local.properties`.

### References Used
- **Spring Data JPA Official Documentation** (Derived Query Methods & `@Query` JPQL with `@Param`): https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html
- **GeeksforGeeks — Spring Boot DTO Pattern & REST APIs** (Separating Entity and DTO layers, `ResponseEntity` status codes): https://www.geeksforgeeks.org/spring-boot-dto-pattern/
- **Baeldung — Spring `@Transactional` & JPA Entity Relationships** (`@ManyToMany`, `@OneToMany`, lazy loading inside transactions): https://www.baeldung.com/transaction-configuration-with-jpa-and-spring
- **Baeldung — `ResponseStatusException` in Spring** (Returning `404` / `409` / `400` cleanly from services): https://www.baeldung.com/spring-response-status-exception

---

## Verification & Postman Collection
- Import `DevConnect.postman_collection.json` into Postman to test all endpoints.
- Verified locally against PostgreSQL:
  - `./mvnw test` (`DevConnectApplicationTests#contextLoads`) passed.
  - End-to-end HTTP verification for Developer & Project create, get by ID, list, PUT, PATCH (confirming untouched fields remain unchanged and `createdAt`/`projectCreatedAt` are preserved), matching/nonmatching skill search, projects by developer ID, `404` on unknown IDs, `409` on duplicate email/phone/title, and persistence across application restart.
