<div align="center">

# HabitHero API

**A Java 17 and Spring Boot REST API for weekly habits, daily check-ins and private accounts.**

Eight endpoints handle token-based sessions and habit tracking. Hibernate stores each account’s data in PostgreSQL.

[**Try HabitHero ↗**](https://habithero-frontend.onrender.com/) · [View the public JSON](https://habithero-backend-gbkh.onrender.com/api/habits) · [Frontend](https://github.com/MahmoudAboAyyash/HabitHero-Frontend) · [50 tests](#testing) · [API reference](#api-reference)

[![Backend tests](https://github.com/MahmoudAboAyyash/HabitHero-Backend/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/MahmoudAboAyyash/HabitHero-Backend/actions/workflows/tests.yml)
![Java 17](https://img.shields.io/badge/Java-17-174E42)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-397621?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-336791?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-1264AC?logo=docker&logoColor=white)

</div>

```mermaid
flowchart LR
  A["Vue 3 client"] <-->|JSON| B["Spring MVC controllers"]
  B --> C["Account and session service"]
  B --> D["Habit repository"]
  C --> E[("PostgreSQL")]
  D --> E
```

**One check-in per day.** A completion request sets a boolean for today's date in Berlin. Sending the same request twice leaves a single entry. The frontend uses the returned dates to calculate weekly goals and streaks.

## Testing

**50 automated tests across both repositories.** The browser suite changes a weekly goal from four days to seven, reloads the page and checks that the saved goal is still seven.

| Suite | Tests | Line coverage | What it checks |
| --- | ---: | ---: | --- |
| [Spring Boot · JUnit 5](src/test/java/com/habithero/habithero) | 25 | 95.74% | Input limits, private accounts and duplicate check-ins |
| [Vue · Vitest](https://github.com/MahmoudAboAyyash/HabitHero-Frontend/tree/main/tests) | 20 | 81.94% | Calendar boundaries, form validation and recovery from failed requests |
| [Chromium · Playwright](https://github.com/MahmoudAboAyyash/HabitHero-Frontend/tree/main/e2e/habits.spec.js) | 5 | — | Saving, reloading, filtering, deleting and signing back in |

Line coverage was measured locally on 14 December 2026 with JaCoCo and Vitest V8. The browser tests run against Spring Boot with a temporary H2 database. [View the backend workflow runs](https://github.com/MahmoudAboAyyash/HabitHero-Backend/actions/workflows/tests.yml).

## API reference

Base URL — `https://habithero-backend-gbkh.onrender.com/api`

Send JSON bodies with `Content-Type: application/json`. Habit requests without an authorization header operate on the **shared public demo**. For a personal list, send `Authorization: Bearer <token>` after registration or login. Sessions expire after 24 hours.

### Habits

| Method | Path | Request | Success |
| --- | --- | --- | --- |
| GET | `/habits` | No body | `200` Habit list ordered by ID |
| POST | `/habits` | Habit details | `201` Created habit |
| PUT | `/habits/{id}` | Habit details | `200` Updated habit |
| PUT | `/habits/{id}/completions/{date}` | `{"completed":true}` or `{"completed":false}` | `200` Updated habit |
| DELETE | `/habits/{id}` | No body | `204` No content |

**Habit details** — a nonblank name of up to 100 characters, an optional description of up to 255 characters and a weekly target from 1 to 7.

```json
{
  "name": "Evening walk",
  "description": "20 minutes in the park",
  "targetPerWeek": 3
}
```

<details>
<summary><strong>Example response after one check-in</strong></summary>

```json
{
  "id": 42,
  "name": "Evening walk",
  "description": "20 minutes in the park",
  "targetPerWeek": 3,
  "active": true,
  "completedDates": ["2026-12-14"]
}
```

</details>

The completion date must be today in `Europe/Berlin`, formatted as `YYYY-MM-DD`. Invalid details or dates return `400`. Updating a missing habit or one outside the current list returns `404`. Deleting an ID outside the current list returns `204` and leaves that habit untouched.

### Accounts

| Method | Path | Request | Success |
| --- | --- | --- | --- |
| POST | `/auth/register` | JSON fields `username` and `password` | `201` Username and token |
| POST | `/auth/login` | JSON fields `username` and `password` | `200` Username and token |
| POST | `/auth/logout` | Bearer token in the header | `204` No content |

Registration accepts 3–32 characters for usernames (ASCII letters, digits, dot, underscore or hyphen) and 12–128 characters for passwords. Usernames are trimmed and lowercased. Invalid registration details return `400`, duplicate usernames return `409`, and invalid credentials or expired sessions on habit requests return `401`.

[HabitAuth](src/main/java/com/habithero/habithero/HabitAuth.java) derives password hashes with salted PBKDF2-HMAC-SHA256 and stores SHA-256 digests of session tokens.

## Development

<details>
<summary><strong>Run unit and integration tests</strong> · Java 17 and the Maven wrapper</summary>

```sh
git clone https://github.com/MahmoudAboAyyash/HabitHero-Backend.git
cd HabitHero-Backend
sh mvnw verify
```

The [HTTP integration tests](src/test/java/com/habithero/habithero/HabitheroApplicationTests.java) start Spring Boot on a random port with an in-memory H2 database. They cover habit CRUD, account isolation, duplicate check-ins, undo and logout. [GitHub Actions](.github/workflows/tests.yml) runs verification on pushes and pull requests.

</details>

<details>
<summary><strong>Run the API locally</strong> · Java 17 and PostgreSQL</summary>

From the cloned repository, point the app at an existing local development database. Replace the sample values with your own. Hibernate updates the schema on startup.

```sh
export DATABASE_JDBC_URL='jdbc:postgresql://localhost:5432/habithero'
export DATABASE_USERNAME='habithero'
export DATABASE_PASSWORD='replace-with-local-password'
export APP_FRONTEND_ORIGIN='http://localhost:5173'
sh mvnw spring-boot:run
```

In a second terminal, check the API and create a local demo habit.

```sh
curl http://localhost:8080/api/habits
curl -X POST http://localhost:8080/api/habits \
  -H 'Content-Type: application/json' \
  -d '{"name":"Evening walk","targetPerWeek":3}'
```

`PORT` defaults to 8080. The allowed frontend origin defaults to the Render frontend. See the [frontend setup](https://github.com/MahmoudAboAyyash/HabitHero-Frontend#development) to connect Vue locally.

</details>

<details>
<summary><strong>Deployment</strong> · Docker and Render</summary>

The [Dockerfile](Dockerfile) builds the application with Maven and runs the JAR on Java 17. Render supplies the PostgreSQL settings through environment variables. The [application configuration](src/main/resources/application.properties) reads those values at runtime.

</details>

## Test coverage

Run `sh mvnw verify` with JDK 17. Open `target/site/jacoco/index.html` for line and branch coverage or download the **backend-coverage** artifact from GitHub Actions.

| Suite | Cases | What it verifies |
| --- | ---: | --- |
| HabitTest | 3 | History after edits, repeated undo and immutable snapshots |
| HabitApiTest | 20 | Input limits, invalid dates, failed edits, registration and isolation between two accounts |
| HabitheroApplicationTests | 2 | HTTP lifecycle, CORS, private tracking, login and logout |

The HTTP tests use a random local port and an in-memory H2 database. They do not verify PostgreSQL-specific behavior. Parameterized cases count each input separately. Browser tests live in the frontend repository.

---

Built by [Mahmoud Abo Ayyash](https://github.com/MahmoudAboAyyash) for the Webtech course at HTW Berlin.
