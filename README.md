# RESTful Config & Secret Store

Alkalmazások konfigurációinak és titkos értékeinek (jelszavak, API kulcsok) kezelésére szolgáló RESTful Web API.
Beadandó a *Modern webszabványok* kurzushoz – Debreceni Egyetem, Informatikai Kar.

> Fejlesztés alatt. README.md készítés alatt.

## Technológiák

- Java 21, Spring Boot 4.2, Spring HATEOAS (HAL)
- Spring Security – HTTP Basic hitelesítés, szerveroldali session nélkül
- Spring Data JPA + PostgreSQL 17 (Docker Compose)
- springdoc-openapi – OpenAPI leírás és Swagger UI
- Bruno – API kollekció és tesztek

## Futtatás

Előfeltétel: JDK 21 és futó Docker Desktop.

```bash
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

A Spring Boot a `compose.yaml` alapján automatikusan elindítja a PostgreSQL konténert. Az adatok a `pgdata` volume-ban tárolódnak, így újraindítás után is megmaradnak.

| Mi | URL |
|---|---|
| Belépési pont | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI leírás | http://localhost:8080/v3/api-docs |

## Erőforrások

Minden útvonal az `/api` prefix alatt érhető el.

| URI | Metódusok | Leírás |
|---|---|---|
| `/api` | GET, HEAD, OPTIONS | Belépési pont |
| `/applications` | GET, HEAD, POST, OPTIONS | Alkalmazások gyűjteménye |
| `/applications/{id}` | GET, HEAD, PUT, PATCH, DELETE, OPTIONS | Alkalmazás; törlés csak adminnak és csak ha nincs környezete (egyébként `409`) |
| `/applications/{id}/environments` | GET, HEAD, POST, OPTIONS | Az alkalmazás környezetei |
| `/environments/{id}` | GET, HEAD, PUT, DELETE, OPTIONS | Környezet; törlés csak ha üres (egyébként `409`) |
| `/environments/{id}/entries` | GET, HEAD, POST, OPTIONS | Bejegyzések; szűrés pl. `?secret=true` |
| `/entries/{id}` | GET, HEAD, PUT, PATCH, DELETE, OPTIONS | Konfigurációs bejegyzés |

A `PATCH` JSON Merge Patch formátumot vár (`application/merge-patch+json`, RFC 7396). Minden erőforrás válaszol `OPTIONS` kérésre `Allow` fejléccel.

## Felhasználók és jogosultságok

| Felhasználó | Szerepkör | Jogok |
|---|---|---|
| `viewer` | VIEWER | Csak olvasás; titkos értékek maszkolva (`******`) |
| `developer` | DEVELOPER | Írás nem éles környezetekben; titkos értékeket nem lát |
| `admin` | ADMIN | Minden művelet, beleértve az éles (`prod`) környezet módosítását és a titkos értékek megtekintését |

Hiányzó vagy hibás hitelesítés: `401 Unauthorized`. Hitelesített, de nem jogosult kérés: `403 Forbidden`.
Ugyanarra az erőforrásra a felhasználó szerepkörétől függően más reprezentáció érkezik.

A titkos értékek az adatbázisban titkosítva (AES-GCM) tárolódnak; a kulcs környezeti változóból érkezik.

## A REST megkötések teljesülése

| Megkötés | Hogyan teljesül |
|---|---|
| **Kliens–szerver** | Az API csak erőforrás-reprezentációkat szolgáltat; bármilyen kliens (Bruno, böngésző, Swagger UI) használhatja, a felhasználói felület független a szervertől. |
| **Állapotmentesség** | Nincs szerveroldali session (`SessionCreationPolicy.STATELESS`). Minden kérés tartalmazza a hitelesítéshez szükséges adatokat (`Authorization: Basic ...`), a szerver kérések között nem tárol klienskontextust. |
| **Gyorsítótárazhatóság** | Minden `GET` válasz `Cache-Control` fejlécet kap. Nem titkos bejegyzéseknél `ETag` alapú feltételes `GET` (`If-None-Match` → `304 Not Modified`). Titkos értéket tartalmazó válaszok: `Cache-Control: no-store`, `Vary: Authorization`. |
| **Egységes interfész** | Erőforrások URI-val azonosítva; manipuláció reprezentációkon keresztül (JSON); önleíró üzenetek (szabványos metódusok, státuszkódok, media type-ok, RFC 9457 hibaválaszok); HATEOAS (lásd lent). |
| **Rétegzett rendszer** | A kliens nem tudja és nem kell tudnia, hogy közvetlenül a szerverrel vagy közbülső réteggel (proxy, cache, gateway) kommunikál; a cache-fejlécek ezt támogatják. |
| **Code-on-Demand** | Opcionális, nincs megvalósítva. |

## HATEOAS (Richardson Maturity Model, Level 3)

A reprezentációk HAL formátumúak (`application/hal+json`). Az `/api` belépési pontból kiindulva minden erőforrás linkek követésével elérhető.

Használt IANA-regisztrált link relation típusok:

| Rel | Jelentés |
|---|---|
| `self` | Maga az erőforrás |
| `collection` | A gyűjtemény, amelynek az elem része |
| `item` | A gyűjtemény egy eleme |
| `up` | A hierarchiában eggyel feljebb lévő erőforrás |
| `edit` | Az erőforrás módosítható URI-ja (csak ha a felhasználó jogosult) |
| `service-desc` | Az OpenAPI leírás |
| `first`, `prev`, `next`, `last` | Lapozás a gyűjteményekben |

## Hibakezelés

Minden hibaválasz RFC 9457 szerinti `application/problem+json`. Jellemző státuszkódok:

| Kód | Mikor |
|---|---|
| `201 Created` + `Location` | Sikeres létrehozás |
| `204 No Content` | Sikeres törlés |
| `304 Not Modified` | Feltételes `GET`, változatlan erőforrás |
| `400 Bad Request` | Érvénytelen kérés törzs |
| `401 Unauthorized` | Hiányzó / hibás hitelesítés |
| `403 Forbidden` | Nincs jogosultság |
| `404 Not Found` | Nem létező erőforrás |
| `406 Not Acceptable` | Nem támogatott `Accept` |
| `409 Conflict` | Nem üres alkalmazás / környezet törlése |
| `415 Unsupported Media Type` | Nem támogatott `Content-Type` |

## Biztonság

- **CORS** minden műveletre, a hitelesítést igénylőkre is (`Access-Control-Allow-Headers: Authorization, ...`).
- **Content-Security-Policy**: az API válaszain szigorú (`default-src 'none'; frame-ancestors 'none'`), a Swagger UI oldalain lazább, hogy a felület betöltődjön.

## Bruno kollekció

A `bruno/` mappa tartalmazza a kollekciót, amely bemutatja a fenti követelményeket, beleértve a hibaeseteket és a feltételes kéréseket.
