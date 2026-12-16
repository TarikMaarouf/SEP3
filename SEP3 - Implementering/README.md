# ShiftMatch

Vikarbemandingssystemet fra analyse- og designdokumentet. Alle 17 systemoperationer og alle 18 funktionelle krav er lavet, og derudover beskeder, notifikationer og kalender (FR-19 til FR-21, se nedenfor), og systemet består af fire containere (designdokumentets kapitel 2):

```
Browser --> Blazor webserver (C#) --REST--> logikserver (Java/Spring Boot) --gRPC--> matchingserver (C#)
                                                    |
                                                    +--SQL--> PostgreSQL (Docker)
```

Webserverens design bygger på gruppens design fra mappen `Frontend C# - ShiftMatch`. Menuen, headeren og begge dashboards følger det nye dashboard-design i et blåt tema: nøgletal øverst, kommende vagter, nye ansøgninger (skolen) eller mine ansøgninger (vikaren), et søjlediagram for de kommende 7 dage, kompetencebehov, hurtige handlinger og vagtkalenderen. Alle tal på dashboardet kommer fra systemets egne data.

## Sprog i koden

Al kode, kontrakterne, databasen og alle diagrammer er på engelsk. Rapportens tekst, teksten på hjemmesiden og fejlbeskeder til brugeren er på dansk (DD6 i designdokumentets afsnit 4.1). Systemoperationerne har samme navn i designet og koden, fx `applyForShift` i Java og `ApplyForShiftAsync` i C#. Analysedokumentet bruger de danske navne (fx `ansøgOmVagt`), og noten øverst i analysedokumentet viser, hvad de hedder på engelsk.

| Begreb         | Koden          | Databasen                          |
| -------------- | -------------- | ---------------------------------- |
| Vagt           | `Shift`        | `shift`                            |
| Vikar          | `Substitute`   | `app_user` med rollen `SUBSTITUTE` |
| Arbejdsgiver   | `Employer`     | `app_user` med rollen `EMPLOYER`   |
| Ansøgning      | `Application`  | `application`                      |
| Kompetence     | `Competence`   | `competence`                       |
| Tilgængelighed | `Availability` | `availability`                     |
| Tidsrum        | `TimeRange`    | `start_time`, `end_time`           |
| Vurdering      | `Assessment`   | –                                  |

## Mapper

| Mappe             | Indhold                                                                            | Kursus   |
| ----------------- | ---------------------------------------------------------------------------------- | -------- |
| `contracts/`      | `matching.proto`, den fælles gRPC-kontrakt (designdokumentet 3.7)                  | DSY      |
| `database/`       | `01-schema.sql` (designdokumentet 6.6) og `02-testdata.sql`                        |          |
| `logikserver/`    | Java/Spring Boot: REST API, login med token, forretningsregler, JPA og gRPC-klient | DSY      |
| `matchingserver/` | C#-gRPC-server med reglerne                                                        | DNP, DSY |
| `webserver/`      | Blazor Web App med siderne for vikar og arbejdsgiver                               | DNP      |
| `tests/`          | Webserverens unit tests, systemtests og accepttests                                |          |
| `ShiftMatch.slnx` | Løsning med alle C#-projekter til Rider eller Visual Studio                        |          |

## Krav

- Docker Desktop
- .NET 10 SDK
- Java 25 eller nyere (LTS) og Maven
- Microsoft Edge (bruges af accepttestene)

## Start

Det nemmeste er startscriptet. Det starter databasen og åbner de tre servere i hver sit vindue, så man kan følge kaldene. Er port 8081 optaget, bruger logikserveren 8082. Til sidst åbnes browseren.

```
powershell -ExecutionPolicy Bypass -File start-all.ps1              # med de data, der er i databasen
powershell -ExecutionPolicy Bypass -File start-all.ps1 -FreshData   # forfra med testdata (sletter ændringer)
```

Man kan også starte delene i denne rækkefølge, hver i sin terminal:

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

Testdataene har 6 skoler, 20 vikarer, 60 vagter (37 ledige 1-2 uger frem og 23 tildelte fra 4 dage siden til 6 dage frem), 107 ansøgninger, 27 beskeder og 133 notifikationer. De er fiktive og laves af `database/generate_testdata.py`, som skriver `02-testdata.sql`. Alle har adgangskoden `Test1234`.

| Skoler (arbejdsgivere)                                                                                                      |                                                                                                             |
| --------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------- |
| `kontor@strandskolen.dk`                                                                                                    | "Dansk i 4.b" har ansøgerne Anna (relevant), Bo (mangler dansk, D1) og Cecilie (tilgængelig fra kl. 10, D2) |
| `kontor@bakkeskolen.dk`, `kontor@engskolen.dk`, `kontor@fjordskolen.dk`, `kontor@skovbrynetskole.dk`, `kontor@soeskolen.dk` | Hver har ledige vagter med relevante og ikke-relevante ansøgere                                             |

Vikarerne logger ind med fornavnet: `anna@vikar.dk`, `bo@`, `cecilie@`, `david@`, `emma@`, `frederik@`, `gry@`, `hassan@`, `ida@`, `jonas@`, `karla@`, `lukas@`, `maja@`, `noah@`, `olivia@`, `peter@`, `rikke@`, `sara@`, `tobias@` og `yasmin@vikar.dk`. Hver vikar har mellem 1 og 12 ledige vagter, der passer. Nederst i `02-testdata.sql` står, hvor mange hver har.

Vagterne ligger altid en til to uger frem fra det tidspunkt, databasen blev oprettet. Start forfra med friske testdata med `start-all.ps1 -FreshData` eller `docker compose down -v` og derefter `docker compose up -d`.

## Match

Begge roller har siden **Match** (hjertet i menuen), der viser de samme systemoperationer som kort, ét ad gangen:

|       | Kortene viser                                                                                      | ♥                                               | ✗                                           |
| ----- | -------------------------------------------------------------------------------------------------- | ----------------------------------------------- | ------------------------------------------- |
| Vikar | De ledige vagter, der passer til vikarens kompetencer og tilgængelighed (D1, D2), med begrundelsen | Ansøg om vagten (`applyForShift`)               | Spring over. Gemmes kun i vikarens browser. |
| Skole | Ansøgerne til skolens ledige vagter, de relevante først (D6), med begrundelsen                     | Godkend og tildel vagten (`approveApplication`) | Afvis ansøgningen (`rejectApplication`)     |

Når vikaren har sagt ja (ansøgt), og skolen har sagt ja (godkendt), er det et match. Begge ser det under "Matches", og vikaren får beskeden "Det er et match!" næste gang, siden åbnes. Piletasterne ← og → virker også. Skolerne ser kun vikarer, der har ansøgt, jf. D5.

## Beskeder, notifikationer og kalender

Når skolen og vikaren har sagt ja til hinanden, skal de kunne tale sammen om vagten. Derfor er der en klokke i headeren på alle sider (notifikationerne, med et rødt tal for de ulæste) og en vagtkalender på begge dashboards. De er ikke med i analyse- og designdokumentet endnu.

| Krav  | Hvad                                                                                                                                                                                                         | Systemoperation                             | REST                                                     |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------- | -------------------------------------------------------- |
| FR-19 | Skolen og den tildelte vikar kan skrive beskeder om en tildelt vagt. Ingen andre kan læse dem, og der kan først skrives, når vagten er tildelt. Højst 1000 tegn.                                             | `getMessages`, `sendMessage`                | `GET`/`POST /api/shifts/{id}/messages`                   |
| FR-20 | Brugeren får en notifikation, når nogen ansøger (skolen), ved godkendelse og afvisning (vikaren) og ved en ny besked (modtageren). Notifikationerne om en vagt bliver læst, når beskederne åbnes.            | `getNotifications`, `markNotificationsRead` | `GET /api/notifications`, `POST /api/notifications/read` |
| FR-21 | En ugekalender med brugerens vagter. Skolen ser alle sine vagter med vikarens initialer, og vikaren ser sine tildelte vagter og dem, vikaren venter på svar om. En blå prik betyder, at vagten har beskeder. | `getCalendar`                               | `GET /api/calendar`                                      |
| FR-19 | Siden Beskeder i menuen (begge roller) viser alle samtaler om brugerens tildelte vagter, nyeste først, med antal ulæste. Menuen viser et rødt tal for de ulæste beskeder.                                    | `getConversations`                          | `GET /api/conversations`                                 |

Når man klikker på en vagt på dashboardet, åbnes selve vagten (`/employer/shifts/{id}` eller `/substitute/shifts/{id}`) med detaljerne og, hvis vagten er tildelt, beskederne ved siden af. "Se alle" åbner listen.

Der er to nye fejlkoder: `SHIFT_NOT_ASSIGNED` (409) og `MESSAGE_TOO_LONG` (400), og to nye tabeller: `message` og `notification`. En notifikation har en type (`APPLIED`, `APPROVED`, `REJECTED` eller `MESSAGE`), så klokken ved, om et klik skal åbne beskederne, ansøgerne eller ansøgningerne. Webserveren henter nye beskeder hvert 5. sekund, mens beskedpanelet er åbent, og nye notifikationer hvert 20. sekund.

Prøv det: log ind som `anna@vikar.dk`, klik på vagten "Dansk i 6.a" i kalenderen, og skriv en besked. Log derefter ind som `kontor@fjordskolen.dk` i et andet vindue. Klokken har et rødt tal, og beskeden står øverst, når man klikker på den.

## Test

Testene er delt i fire niveauer:

| Niveau            | Hvor                                                                          | Hvad                                                                                                                                                                                     | Kræver         |
| ----------------- | ----------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- |
| Unit tests        | `logikserver/src/test/.../entities`, `security`, `services`                   | Entiteternes regler, token og adgangskoder, servicernes regler med Mockito i stedet for database og matchingserver, herunder beskeder, notifikationer og kalender (`MessageServiceTest`) | Intet          |
|                   | `matchingserver/ShiftMatch.Matching.Tests` (`MatchingAssessorTests`)          | Reglerne D1, D2 og DD3                                                                                                                                                                   | Intet          |
|                   | `tests/ShiftMatch.Web.Tests`                                                  | API-klienterne, token i headeren, fejlbeskeder og formatering                                                                                                                            | Intet          |
| Integrationstests | `logikserver/src/test/.../integration/ApiIntegrationTest`                     | REST API, services og JPA mod en rigtig PostgreSQL i Docker (Testcontainers), herunder samtidige godkendelser (NFR-05)                                                                   | Docker         |
|                   | `logikserver/src/test/.../integration/GrpcMatchingClientIntegrationTest`      | gRPC-klienten mod en gRPC-server bygget fra `matching.proto`                                                                                                                             | Intet          |
|                   | `matchingserver/ShiftMatch.Matching.Tests` (`MatchingServerIntegrationTests`) | Den rigtige matchingserver kaldt over gRPC                                                                                                                                               | Intet          |
| Systemtests       | `tests/ShiftMatch.SystemTests`                                                | Hele systemet over REST: logikserver, den rigtige matchingserver og databasen                                                                                                            | Systemet kører |
| Accepttests       | `tests/ShiftMatch.AcceptanceTests`                                            | Én eller flere tests pr. user story i browseren, navngivet efter acceptkriterierne (Givet–Når–Så)                                                                                        | Systemet kører |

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
3. Stop matchingserveren, og åbn ansøgerne igen. Siden viser "Vurderingen kan ikke foretages lige nu", og ansøgerne står som "Ikke vurderet", men de kan stadig godkendes eller afvises (NFR-07).
4. Godkend en ansøger. Vagten bliver tildelt, og de andre ansøgninger afvises.

## Databasen i DataGrip

| Felt                  | Værdi                   |
| --------------------- | ----------------------- |
| Type                  | PostgreSQL              |
| Host                  | localhost               |
| Port                  | 5440                    |
| Database              | shiftmatch              |
| Bruger og adgangskode | shiftmatch / shiftmatch |

## Ikke med

- HTTPS mellem browser, webserver og logikserver (designdokumentet afsnit 1.6). Under udvikling bruges HTTP.
- Nøglen, som tokenet signeres med, og databasens adgangskode kan sættes med miljøvariablerne `SHIFTMATCH_TOKEN_SECRET` og `SHIFTMATCH_DB_PASSWORD`. Udviklerværdierne i `application.properties` bruges kun lokalt.
