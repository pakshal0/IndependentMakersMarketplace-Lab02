# Independent Makers Marketplace

Spring Boot Lab 02. A directory of sellers and the products they list. Each product belongs to one seller.

## Setup

You need Java 17 or newer. The Maven wrapper is included. It uses Spring Boot 4.1.

```bash
sh mvnw spring-boot:run
```

The API runs at `http://localhost:8080`.

## Database

The app uses H2, a relational database that needs no installation. It is saved in the `data/` folder, so records survive a restart. To start fresh, stop the app and delete `data/`.

| Table | Holds |
|---|---|
| `seller_profiles` | Shop name, unique email, description |
| `seller_profile_tags` | Maker categories |
| `products` | Name, description, `owner_id` foreign key |
| `product_tags` | Category tags |

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/profiles` | Create a seller |
| GET | `/api/profiles` | List sellers |
| GET | `/api/profiles/{id}` | Get one seller |
| PUT | `/api/profiles/{id}` | Replace a seller |
| PATCH | `/api/profiles/{id}` | Change some fields |
| GET | `/api/profiles/search?tag=ceramics` | Find sellers by tag |
| POST | `/api/listings` | Create a product |
| GET | `/api/listings` | List products |
| GET | `/api/listings/{id}` | Get one product |
| PUT | `/api/listings/{id}` | Replace a product |
| PATCH | `/api/listings/{id}` | Change some fields |
| GET | `/api/listings/search?tag=drinkware` | Find products by tag |
| GET | `/api/listings/by-owner/{ownerId}` | List a seller's products |

Status codes: 201 for create, 200 for reads and updates, 400 for invalid input, 404 for a missing record or owner, 409 for an email already in use.

### Example

```bash
curl -X POST localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","tags":["ceramics"]}'

# Use the id from the response as ownerId (1 on a fresh database)
curl -X POST localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"ownerId":1}'

curl "localhost:8080/api/profiles/search?tag=CERAMICS"
curl "localhost:8080/api/listings/search?tag=drinkware"
curl localhost:8080/api/listings/by-owner/1

curl -X PATCH localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"description":"Handmade green mug"}'
```

## How a request flows

`POST /api/listings` goes through these steps:

1. `ProductController.create` receives the JSON as a `ProductCreateRequest`. `@Valid` rejects bad input with 400.
2. `ProductService.create` finds the owner, or returns 404. It then builds a `Product` entity.
3. `ProductRepository.save` writes it to the database, which generates the ID.
4. The service turns the entity into a `ProductResponse`, and the controller returns it with 201.

The seller module works the same way. Its service also returns 409 when the email is taken.

## DTO decisions

- **Create and Replace** need every editable field. `tags` can be an empty list but not missing.
- **Patch** fields are all optional. A missing field and an explicit `null` both mean "leave unchanged". Send `"tags": []` to clear the tags. Blank text is a 400.
- **Response** includes the generated ID. A product response has `ownerId`, not the whole seller.
- IDs are never in a request body's DTO, so a client cannot change them.
- `ownerId` is editable, so a product can move to another existing seller.
- Emails and tags are trimmed or lower-cased before saving. This makes the email unique without regard to case.

## Verification

Run the automated tests:

```bash
sh mvnw test
```

| Check | Test |
|---|---|
| Create, list, retrieve, DTO fields | `createReturns201AndDtoFields`, `listAndRetrieve` |
| PUT needs the full state and keeps the ID | `putReplacesEverythingButTheId` |
| PATCH keeps other fields, `null` is ignored | `patchChangesOnlySuppliedFields` |
| Mixed-case search, no results | `searchIgnoresCaseAndMatchesTheWholeTag` |
| Existing and unknown owner | `listingsByOwner` |
| 400, 404 and 409 | `invalidInputReturns400`, `missingRecordOrOwnerReturns404`, `duplicateEmailReturns409` |
| Records survive a restart | `RestartPersistenceTest` |

Result: 10 tests run, 0 failures (GitHub Actions, 23 December 2026).

GitHub also runs these tests on every push. The results are in the Actions tab.

For manual checks, import `postman/marketplace.postman_collection.json` into Postman and run the folders in order on a fresh database.
