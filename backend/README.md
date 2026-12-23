# backend

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw quarkus:dev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## User authentication

The API provides `POST /api/auth/register`, `POST /api/auth/login`, and the authenticated
`GET /api/auth/me`. Login accepts an `identifier` containing either the email or username.
Passwords are stored as BCrypt hashes; registration creates users with the `USER` role.
Access tokens use RS256 and expire after one hour.

The authenticated `GET /api/tracks` endpoint returns track metadata ordered newest first.
An optional `q` query parameter searches titles and artists; audio bytes are never included
in the list response.

The authenticated `POST /api/tracks` endpoint accepts an MP3 in the multipart field `file`.
Uploads are limited to 25 MiB, validated by extension, MIME type, and MP3 signature, and
stored in PostgreSQL with metadata read from ID3 tags (or sensible title/artist fallbacks).

The authenticated `GET /api/tracks/{id}/stream` endpoint streams audio in chunks from
PostgreSQL and supports single byte ranges, including open-ended and suffix ranges. It returns
`206 Partial Content` with range headers, or `416 Range Not Satisfiable` for invalid ranges.

Any active authenticated user can delete a track with `DELETE /api/tracks/{id}`. The related
audio data is deleted through the database foreign key's `ON DELETE CASCADE`.

Run the byte-range and track-resource tests with:

```shell script
./mvnw -Dtest=ByteRangeTest,TrackResourceTest test
```

Configure these environment variables before starting the backend:

- `DATABASE_USERNAME` and `DATABASE_PASSWORD`
- `DATABASE_URL` (optional; defaults to `jdbc:postgresql://localhost:5432/spotibyle`)
- `JWT_PRIVATE_KEY_LOCATION` and `JWT_PUBLIC_KEY_LOCATION`, pointing to an RS256 PEM key pair

Keep the private key and database credentials outside the repository. Send the returned
`accessToken` as an `Authorization: Bearer <token>` header when calling `/api/auth/me`.

## Running the full stack with Docker Compose

From the repository root, copy `.env.example` to `.env`, set a strong
`POSTGRES_PASSWORD`, and generate an RS256 key pair at the paths configured by
`JWT_PRIVATE_KEY_FILE` and `JWT_PUBLIC_KEY_FILE`. Set `LOCAL_UID` and
`LOCAL_GID` to the output of `id -u` and `id -g` so the non-root backend process
can read the private key file. For the defaults, run:

```shell
cp .env.example .env
mkdir -p secrets
openssl genrsa -out secrets/jwt-private.pem 2048
openssl rsa -in secrets/jwt-private.pem -pubout -out secrets/jwt-public.pem
docker compose up --build
```

The frontend is available at <http://localhost:4203> and the backend API at
<http://localhost:8083/api>. PostgreSQL is not published on the host: only the
backend can reach it. The database schema is initialized on the first start and
persisted in the `pgdata` volume. Do not reuse the development key pair or `.env` values
in production.

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `target/quarkus-app/lib/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./mvnw package -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar target/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./mvnw package -Dnative
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./target/backend-1.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/maven-tooling>.

## Related Guides

- REST ([guide](https://quarkus.io/guides/rest)): Build RESTful web services and APIs using Jakarta REST (formerly
  JAX-RS)
- REST Jackson ([guide](https://quarkus.io/guides/rest#json-serialisation)): Jackson serialization support for Quarkus
  REST. This extension is not compatible with the quarkus-resteasy extension, or any of the extensions that depend on it
- Hibernate ORM with Panache ([guide](https://quarkus.io/guides/hibernate-orm-panache)): Simplified JPA/Hibernate data
  access layer with active record and repository patterns
- Agroal - DB connection pool ([guide](https://quarkus.io/guides/datasource)): JDBC Datasources and connection pooling
- JDBC Driver - PostgreSQL ([guide](https://quarkus.io/guides/datasource)): Connect to the PostgreSQL database via JDBC

## Provided Code

### Hibernate ORM

Create your first JPA entity

[Related guide section...](https://quarkus.io/guides/hibernate-orm)

[Related Hibernate with Panache section...](https://quarkus.io/guides/hibernate-orm-panache)

### REST

Easily start your REST Web Services

[Related guide section...](https://quarkus.io/guides/getting-started-reactive#reactive-jax-rs-resources)
