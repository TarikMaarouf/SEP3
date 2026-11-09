# ShiftMatch

Vikarbemandingssystemet fra analyse- og designdokumentet. Alle 17 systemoperationer og alle 18 funktionelle krav er lavet, og systemet består af fire containere (designdokumentets kapitel 2):

```
Browser --> Blazor webserver (C#) --REST--> logikserver (Java/Spring Boot) --gRPC--> matchingserver (C#)
                                                    |
                                                    +--SQL--> PostgreSQL (Docker)
```

Webserverens design er gruppens design fra mappen `Frontend C# - ShiftMatch`, nu forbundet til logikserveren og udvidet med arbejdsgiverens sider i samme stil.

## Sprog i koden

Al kode, kontrakterne, databasen og alle diagrammer er på engelsk. Rapportens tekst, teksten på hjemmesiden og fejlbeskeder til brugeren er på dansk (DD6 i designdokumentets afsnit 4.1). Systemoperationerne har samme navn i analysen, designet og koden, fx `applyForShift` i Java og `ApplyForShiftAsync` i C#.

| Begreb | Koden | Databasen |
|---|---|---|
| Vagt | `Shift` | `shift` |
| Vikar | `Substitute` | `app_user` med rollen `SUBSTITUTE` |
| Arbejdsgiver | `Employer` | `app_user` med rollen `EMPLOYER` |
| Ansøgning | `Application` | `application` |
| Kompetence | `Competence` | `competence` |
| Tilgængelighed | `Availability` | `availability` |
| Tidsrum | `TimeRange` | `start_time`, `end_time` |
| Vurdering | `Assessment` | – |

## Mapper

| Mappe | Indhold | Kursus |
|---|---|---|
| `contracts/` | `matching.proto`, den fælles gRPC-kontrakt (designdokumentet 3.7) | DSY |
| `database/` | `01-schema.sql` (designdokumentet 6.6) og `02-testdata.sql` | |
| `logikserver/` | Java/Spring Boot: REST API, login med token, forretningsregler, JPA og gRPC-klient | DSY |
| `matchingserver/` | C#-gRPC-server med reglerne | DNP, DSY |
| `webserver/` | Blazor Web App med siderne for vikar og arbejdsgiver | DNP |
| `tests/` | Webserverens unit tests, systemtests og accepttests | |
| `ShiftMatch.slnx` | Løsning med alle C#-projekter til Rider eller Visual Studio | |

## Krav

- Docker Desktop
- .NET 10 SDK
- Java 25 eller nyere (LTS) og Maven
- Microsoft Edge (bruges af accepttestene)

## Start

Start delene i denne rækkefølge, hver i sin terminal:

```
docker compose up -d                                   # databasen på port 5440

cd matchingserver/ShiftMatch.Matching && dotnet run    # gRPC på port 5001

cd logikserver && mvn spring-boot:run                  # REST på port 8081

cd webserver/ShiftMatch.Web && dotnet run              # http://localhost:5000
```

Åbn http://localhost:5000.

Er port 8081 optaget af et andet program, kan logikserveren og webserveren startes på en anden port uden at ændre filerne:

```
cd logikserver && mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8082
cd webserver/ShiftMatch.Web && LogicServer__Url=http://localhost:8082/ dotnet run
```

## Testbrugere

Alle har adgangskoden `Test1234`.

| E-mail | Rolle | Indhold |
|---|---|---|
| `kontor@strandskolen.dk` | Arbejdsgiver | Vagterne "Dansk i 4.b" (tre ansøgere) og "Matematik i 6.a" |
| `kontor@bakkeskolen.dk` | Arbejdsgiver | "Engelsk i 7.c" og en vagt, der er tildelt Anna |
| `anna@vikar.dk` | Vikar | Relevant til "Dansk i 4.b" og har en kommende vagt |
| `bo@vikar.dk` | Vikar | Mangler dansk, så ikke relevant til "Dansk i 4.b" (D1) |
| `cecilie@vikar.dk` | Vikar | Først tilgængelig fra kl. 10, så ikke relevant (D2) |

Vagterne ligger altid en til to uger frem fra det tidspunkt, databasen blev oprettet. Start forfra med friske testdata: `docker compose down -v` og derefter `docker compose up -d`.

## Test

Testene er delt i fire niveauer:

| Niveau | Hvor | Hvad | Kræver |
|---|---|---|---|
| Unit tests | `logikserver/src/test/.../entities`, `security`, `services` | Entiteternes regler, token og adgangskoder, servicernes regler med Mockito i stedet for database og matchingserver | Intet |
| | `matchingserver/ShiftMatch.Matching.Tests` (`MatchingAssessorTests`) | Reglerne D1, D2 og DD3 | Intet |
| | `tests/ShiftMatch.Web.Tests` | API-klienterne, token i headeren, fejlbeskeder og formatering | Intet |
| Integrationstests | `logikserver/src/test/.../integration/ApiIntegrationTest` | REST API, services og JPA mod en rigtig PostgreSQL i Docker (Testcontainers), herunder samtidige godkendelser (NFR-05) | Docker |
| | `logikserver/src/test/.../integration/GrpcMatchingClientIntegrationTest` | gRPC-klienten mod en gRPC-server bygget fra `matching.proto` | Intet |
| | `matchingserver/ShiftMatch.Matching.Tests` (`MatchingServerIntegrationTests`) | Den rigtige matchingserver kaldt over gRPC | Intet |
| Systemtests | `tests/ShiftMatch.SystemTests` | Hele systemet over REST: logikserver, den rigtige matchingserver og databasen | Systemet kører |
| Accepttests | `tests/ShiftMatch.AcceptanceTests` | Én eller flere tests pr. user story i browseren, navngivet efter acceptkriterierne (Givet–Når–Så) | Systemet kører |

```
cd logikserver && mvn test                                     # unit og integration, Java
dotnet test matchingserver/ShiftMatch.Matching.Tests           # unit og integration, matchingserver
dotnet test tests/ShiftMatch.Web.Tests                         # unit, webserver

# kræver, at hele systemet kører (se Start)
dotnet test tests/ShiftMatch.SystemTests
dotnet test tests/ShiftMatch.AcceptanceTests
```

System- og accepttestene opretter selv deres brugere og vagter, så de ikke afhænger af testdata eller af hinanden. Kører logikserveren på en anden port, sættes `SHIFTMATCH_API_URL=http://localhost:8082/`. Webserverens adresse sættes med `SHIFTMATCH_WEB_URL`. Med `SHIFTMATCH_HEADED=1` kan man se browseren, mens accepttestene kører.

Integrationstesten af samtidige godkendelser fandt en deadlock, når to godkendelser til samme vagt kom på præcis samme tid. Den er rettet med `hibernate.order_updates` i `application.properties`.

## Demo

1. Log ind som `kontor@strandskolen.dk`, vælg "Mine vagter" og "Se ansøgere" ved "Dansk i 4.b". Anna er relevant og står først. Bo og Cecilie vises stadig, men som ikke relevante (D6). "Se begrundelse" viser hvorfor.
2. Log ind som `bo@vikar.dk` i et andet vindue, og tilføj kompetencen "dansk" på profilen. Tryk "Se begrundelse" igen hos arbejdsgiveren. Bo opfylder nu kravet.
3. Stop matchingserveren, og åbn ansøgerne igen. Siden viser "Vurderingen kan ikke foretages lige nu", mens resten af systemet virker (NFR-07).
4. Godkend en ansøger. Vagten bliver tildelt, og de andre ansøgninger afvises.

## Databasen i DataGrip

| Felt | Værdi |
|---|---|
| Type | PostgreSQL |
| Host | localhost |
| Port | 5440 |
| Database | shiftmatch |
| Bruger og adgangskode | shiftmatch / shiftmatch |

## Ikke med

- HTTPS mellem browser, webserver og logikserver (designdokumentet afsnit 1.6). Under udvikling bruges HTTP.
- Nøglen, som tokenet signeres med, står i `application.properties` og skal udskiftes og holdes hemmelig i drift.
