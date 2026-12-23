# Independent Makers Marketplace (Spring Boot / Lab 02)

A Spring Boot REST API for managing a directory of independent makers (`SellerProfile`) and a catalog of their products (`Product`), persisted with Spring Data JPA and MySQL.

## Project Setup

- **Java:** 17
- **Build tool:** Maven (`mvnw` / `mvnw.cmd`)
- **Framework:** Spring Boot 4.2.1 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `mysql-connector-j`)
- **Base package:** `edu.sst.independentmakersmarketplace`
- **Entry point:** `IndependentMakersMarketplaceApplication`

### Database Configuration

The application connects to MySQL using `src/main/resources/application.properties`. Default values can be overridden with environment variables:

| Environment variable | Default value |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/independent_makers_marketplace?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | *(empty)* |

Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update`, so the `seller_profiles`, `seller_profile_tags`, `products`, and `product_tags` tables are created/updated automatically on startup.

### Running the Application

1. Make sure MySQL is running locally.
2. Set database credentials if needed (PowerShell example):
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_password"
   ```
3. Start the server from the `independentmakersmarketplace` directory:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. The API listens on `http://localhost:8080`.

### Running Tests

```powershell
.\mvnw.cmd test -Dtest=SellerProfileApiTest,ProductApiTest
```

> Note: `IndependentMakersMarketplaceApplicationTests` uses `@SpringBootTest` and requires a running MySQL instance.

## Package Structure

```text
src/main/java/edu/sst/independentmakersmarketplace/
├── controller/
│   ├── ProductController.java
│   └── SellerProfileController.java
├── dto/
│   ├── ProductCreateRequest.java
│   ├── ProductPatchRequest.java
│   ├── ProductReplaceRequest.java
│   ├── ProductResponse.java
│   ├── SellerProfileCreateRequest.java
│   ├── SellerProfilePatchRequest.java
│   ├── SellerProfileReplaceRequest.java
│   └── SellerProfileResponse.java
├── entity/
│   ├── Product.java
│   └── SellerProfile.java
├── repository/
│   ├── ProductRepository.java
│   └── SellerProfileRepository.java
├── service/
│   ├── ProductService.java
│   └── SellerProfileService.java
└── IndependentMakersMarketplaceApplication.java
```

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Path | Controller method | Status codes |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201`, `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200`, `400` |

### Product Listings (`/api/listings`)

| Method | Path | Controller method | Status codes |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201`, `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200`, `400`, `404` |

Empty lists and searches with no matches return `200 OK` with `[]`.

## DTO & Update Design Decisions

- **Strict layer separation:** Controllers accept request DTOs for writes and return response DTOs for all reads and writes. JPA entities (`SellerProfile`, `Product`) stay inside the repository and service layers.
- **Separate DTOs per operation:**
  - `CreateRequest` and `ReplaceRequest` are Java `record`s requiring the full editable state with Jakarta Bean Validation annotations.
  - `PatchRequest` classes track whether each field was actually supplied in JSON via setter flags (`shopNameProvided`, `emailProvided`, `descriptionProvided`, `tagsProvided`, `nameProvided`, `ownerIdProvided`).
  - `Response` DTOs are immutable Java `record`s containing the generated `id` and resource fields (`ProductResponse` exposes `ownerId`, not the `SellerProfile` entity).
- **Explicit `null` handling in `PATCH`:**
  - **Omitted fields** are left untouched and preserve their existing database values.
  - **Explicit `null`** (for example, `{"shopName": null}` or `{"name": null}`) is detected because the JSON setter is invoked with `null`, and is rejected with `400 Bad Request` because all resource fields are non-nullable.
- **Generated IDs:** Neither entity exposes a setter for `id`, and services always update the persisted entity instance rather than overwriting its ID.
- **Email normalization & uniqueness:** Contact emails are trimmed and lowercased before persistence and checked with `findByEmailIgnoreCase`. On `PUT`/`PATCH`, a seller may keep their own email (regardless of case), while colliding with another seller returns `409 Conflict`.
- **Tag normalization & search:** Tags are trimmed and deduplicated case-insensitively while preserving order. Custom JPQL queries use bound parameters (`:tag`) with `DISTINCT` and `LOWER(t) = LOWER(:tag)` to match complete tags case-insensitively without duplicates.
- **Owner lookups:** `ProductService.findByOwnerId` verifies that the profile exists via `sellerProfileRepository.existsById(ownerId)` before querying `productRepository.findByOwner_Id(ownerId)`. Unknown owners return `404 Not Found`; existing owners with no listings return `200 OK` with `[]`.

## Sample Walkthrough (curl)

1. **Create Clay Studio** (`201 Created`):
   ```bash
   curl -X POST http://localhost:8080/api/profiles \
     -H "Content-Type: application/json" \
     -d '{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}'
   ```
2. **Create Glazed tea mug under profile 1** (`201 Created`):
   ```bash
   curl -X POST http://localhost:8080/api/listings \
     -H "Content-Type: application/json" \
     -d '{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}'
   ```
3. **Search profile by mixed-case tag** (`200 OK`):
   ```bash
   curl "http://localhost:8080/api/profiles/search?tag=CeRaMiCs"
   ```
4. **Search listing by mixed-case tag** (`200 OK`):
   ```bash
   curl "http://localhost:8080/api/listings/search?tag=DrInKwArE"
   ```
5. **Retrieve listings by owner** (`200 OK`):
   ```bash
   curl http://localhost:8080/api/listings/by-owner/1
   ```
6. **Patch one field while preserving the rest** (`200 OK`):
   ```bash
   curl -X PATCH http://localhost:8080/api/listings/1 \
     -H "Content-Type: application/json" \
     -d '{"description":"Wheel-thrown blue stoneware mug"}'
   ```

## Postman Collection

Import `postman/IndependentMakersMarketplace.postman_collection.json` into Postman. It includes requests for both modules, the Clay Studio / Glazed tea mug walkthrough, `PUT` vs `PATCH`, explicit `null` rejection, mixed-case tag search, empty results, missing records, duplicate email (`409`), and unknown owner lookups (`404`).

## Verification Results

Automated MockMvc API tests (`SellerProfileApiTest` and `ProductApiTest`) were run with Maven (`maven-surefire-plugin:3.6.1`, Java 17 target):

- `SellerProfileApiTest`: **8 passed, 0 failed**
  - Create Clay Studio returns `201` with DTO
  - Duplicate email (case-insensitive) returns `409`
  - Invalid input returns `400`
  - Missing profile returns `404`
  - `PUT` replaces full state and allows keeping own email
  - `PATCH` updates one field and preserves all others
  - `PATCH` with explicit `null` returns `400`
  - Tag search matches mixed case, returns `[]` on no matches, returns `400` on blank tag
- `ProductApiTest`: **8 passed, 0 failed**
  - Create Glazed tea mug returns `201` with DTO (`ownerId`)
  - Create with unknown owner returns `404`
  - `PUT` replaces all fields including `ownerId`
  - `PATCH` updates one field and preserves all others
  - `PATCH` with explicit `null` returns `400`
  - `findByOwnerId` checks owner existence first and returns listings
  - Unknown owner lookup returns `404` without querying products
  - Tag search matches mixed case and returns `[]` on no matches
- **Total:** `16 tests run, 0 failures, 0 errors, 0 skipped`

### Remaining Manual Check Before Submission

Start your local MySQL server and run the application to verify:
1. Tables are created in MySQL and records survive an application restart.
2. All requests in the Postman collection succeed against the live server.
3. Push to GitHub and submit the repository URL and commit hash in the Lab 02 form.
