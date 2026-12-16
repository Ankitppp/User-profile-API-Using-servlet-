# User Profile API (Java Servlets + PostgreSQL, no Spring)

## Stack
Jakarta Servlet 5 · PostgreSQL · HikariCP · Jackson · jBCrypt · Logback · Maven

## API (only these endpoints)
| Method | Path           | Auth        | Purpose                          |
|--------|----------------|-------------|----------------------------------|
| POST   | /api/register  | none        | Register a new user              |
| GET    | /api/profile   | Basic auth  | Read own profile                 |
| PUT    | /api/profile   | Basic auth  | Update email / fullName / password |
| DELETE | /api/profile   | Basic auth  | Delete own account               |

Basic auth = `Authorization: Basic base64(username:password)` (`curl -u user:pass`).

## Setup
1. Create DB:  `createdb profiledb`   (table is auto-created on startup)
2. Env vars (defaults in brackets):
   `DB_URL` [jdbc:postgresql://localhost:5432/profiledb], `DB_USER` [postgres], `DB_PASSWORD` [postgres]
3. Run: `mvn jetty:run`  (http://localhost:8080)
   or `mvn package` and deploy `target/user-profile-api.war` to Tomcat 10.1+ (as ROOT.war).

## Try it
```bash
curl -i -X POST localhost:8080/api/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"s3cretPass!","email":"alice@example.com","fullName":"Alice A"}'

curl -i -u alice:s3cretPass! localhost:8080/api/profile

curl -i -u alice:s3cretPass! -X PUT localhost:8080/api/profile -H 'Content-Type: application/json' \
  -d '{"fullName":"Alice Anderson"}'

curl -i -u alice:s3cretPass! -X DELETE localhost:8080/api/profile
```

## Request logging
`RequestLoggingFilter` logs every `/api/*` call (id, method, URI, IP, user, status, duration) to the
console and `logs/api-requests.log` (rolling). Passwords/Authorization headers/bodies are never logged.
