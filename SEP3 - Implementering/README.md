# ShiftMatch – walking skeleton

En tynd funktion gennem hele systemet: en arbejdsgiver ser ansøgerne til en vagt, markeret som relevante eller ikke relevante (UC-9 trin 1–3, FR-15). Funktionen går gennem alle fire containere fra designdokumentets kapitel 2:

```
Blazor (C#) --REST--> logikserver (Java/Spring Boot) --gRPC--> matchingserver (C#)
                              |
                              +--SQL--> PostgreSQL (Docker)
```

Forløbet er vist i sekvensdiagrammet for hentAnsøgere i designdokumentets afsnit 5.4.

## Mapper

| Mappe | Indhold | Kursus |
|---|---|---|
| `kontrakter/` | `matching.proto`, den fælles gRPC-kontrakt (designdokumentet 3.7) | DSY |
| `database/` | `01-schema.sql` (designdokumentet 6.6) og `02-testdata.sql` | |
| `matchingserver/` | C#-gRPC-server med reglerne og unit tests | DNP, DSY |
| `logikserver/` | Java/Spring Boot med REST API, JPA og gRPC-klient | DSY |
| `webserver/` | Blazor Web App | DNP |
| `ShiftMatch.slnx` | Løsning med C#-projekterne til Rider eller Visual Studio | |

## Krav

- Docker Desktop
- .NET 10 SDK
- Java 25 eller nyere (LTS) og Maven

## Start

Start delene i denne rækkefølge, hver i sin terminal:

```
docker compose up -d                                   # databasen på port 5440

cd matchingserver/ShiftMatch.Matching && dotnet run    # gRPC på port 5001

cd logikserver && mvn spring-boot:run                  # REST på port 8081

cd webserver/ShiftMatch.Web && dotnet run              # http://localhost:5000
```

Åbn http://localhost:5000 og vælg "Se ansøgere" ved vagten "Dansk i 4.b".

Logikserveren bruger port 8081, da 8080 ofte er optaget af andre programmer. Databasen bruger port 5440, så den ikke støder sammen med lokale PostgreSQL-installationer.

### Logikserveren i VS Code

VS Codes Java-udvidelse bygger projektet i baggrunden. Den bygger i mappen `target-ide`, mens Maven i terminalen bygger i `target`, så de ikke sletter hinandens klasser (profilen `ide` i `pom.xml`). Den gRPC-kode, der genereres ud fra `matching.proto`, ligger i `logikserver/src/main/generated`. Mappen laves af Maven og er ikke i Git.

Viser VS Code røde fejl ved fx `MatchingServiceGrpc`, så kør `mvn compile` én gang i `logikserver`, og vælg "Java: Clean Java Language Server Workspace" i kommandopaletten (Ctrl+Shift+P).

## Testdata

Vagten "Dansk i 4.b" kræver dansk og børneattest og har tre ansøgere:

| Ansøger | Vurdering | Hvorfor |
|---|---|---|
| Anna Andersen | Relevant | Har begge kompetencer og er tilgængelig hele vagten |
| Bo Berg | Ikke relevant | Mangler dansk (D1) |
| Cecilie Clausen | Ikke relevant | Er først tilgængelig fra kl. 10 (D2) |

Vagterne ligger altid en uge frem i tiden fra det tidspunkt, databasen blev oprettet.

## Demo til feedbacksessionen

1. Vis siden med de tre ansøgere. Anna er relevant, Bo og Cecilie er ikke, men vises stadig (D6).
2. Giv Bo kompetencen dansk i databasen, og tryk "Opdater". Bo bliver relevant, hvilket viser, at data går hele vejen gennem systemet:
   ```sql
   INSERT INTO vikar_kompetence VALUES (3, 1);
   ```
3. Stop matchingserveren, og tryk "Opdater". Siden viser "Ansøgerne kan ikke vurderes lige nu", hvilket viser, at matchingserveren er en selvstændig komponent (NFR-07).
4. Fjern Bos kompetence igen:
   ```sql
   DELETE FROM vikar_kompetence WHERE vikar_id = 3 AND kompetence_id = 1;
   ```

## Databasen i DataGrip

| Felt | Værdi |
|---|---|
| Type | PostgreSQL |
| Host | localhost |
| Port | 5440 |
| Database | shiftmatch |
| Bruger og adgangskode | shiftmatch / shiftmatch |

Start forfra med tomme testdata: `docker compose down -v` og derefter `docker compose up -d`.

## Test

```
dotnet test matchingserver/ShiftMatch.Matching.Tests
```

Testene afprøver reglerne D1, D2 og DD3 i matchingserveren.

## Ikke med endnu

Walking skeleton viser arkitekturen, ikke den færdige funktionalitet. Følgende mangler og laves under implementeringen:

- Login og token (DD1). Arbejdsgiveren er indtil videre fast (`shiftmatch.skelet.arbejdsgiver-id` i `application.properties`).
- De øvrige systemoperationer, herunder godkendelse med låsning (designdokumentet afsnit 5.5).
- HTTPS mellem webserver og logikserver.
