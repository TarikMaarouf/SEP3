# ShiftMatch

Vikarvagt- og medarbejderbooking. Semesterprojekt på 3. semester (SEP3 – Heterogene Systemer), VIA University College, Campus Horsens.

## Om projektet

ShiftMatch er en digital platform, der forbinder arbejdsgivere med vikarer og medarbejdere, som søger ledige vagter.

Arbejdsgivere opretter vagter med tidspunkt, lokation, kompetencekrav og arbejdsopgaver. Vikarer opretter en profil med kompetencer, erfaring og tilgængelighed. Systemet sammenholder vagternes krav med kandidaternes profiler og gør det muligt at ansøge om en vagt og få den tildelt.

Projektet er et studieprojekt og er ikke tiltænkt produktionsbrug.

## Kursuskrav og hvordan de indfries

| Krav | Hvordan det indfries i ShiftMatch |
|---|---|
| Distribueret system | Systemet består af flere selvstændige services, der kører som separate processer |
| Heterogent (Java og C#) | Logiklaget er skrevet i Java, klient og datalag i C# |
| Server-til-server-kommunikation | Logikserveren kommunikerer med dataserveren over gRPC |
| Mindst to netværksteknologier | REST mellem klient og logikserver, gRPC mellem logikserver og dataserver |
| GUI til klienten | Webklient med dashboard for både arbejdsgiver og vikar |
| En eller flere databaser | PostgreSQL |
| Versionsstyring gennem hele forløbet | Dette repository, med feature-branches og pull requests |

## Arkitektur

```mermaid
flowchart TD
    A["Klient<br/>Blazor (C#)"] -->|REST / JSON| B["Logikserver<br/>Spring Boot (Java)<br/>forretningsregler og validering"]
    B -->|gRPC| C["Dataserver<br/>.NET + Entity Framework Core (C#)"]
    C --> D[("PostgreSQL")]
```

Ansvarsfordelingen er som følger.

**Klienten** står for præsentation og brugerinteraktion. Den indeholder ingen forretningsregler.

**Logikserveren** er systemets eneste kilde til forretningsregler. Al validering sker her, uafhængigt af hvilken klient der kalder. Det gælder blandt andet reglen om, at en vikar ikke kan tildeles to overlappende vagter.

**Dataserveren** står for persistering og er det eneste led, der har adgang til databasen.

## Teknologier

| Lag | Teknologi |
|---|---|
| Klient | Blazor (.NET) |
| Logikserver | Java, Spring Boot |
| Dataserver | C#, .NET, Entity Framework Core |
| Database | PostgreSQL |
| Kommunikation | REST/JSON, gRPC |
| Byggeværktøjer | Maven (Java), dotnet CLI (C#) |

## Projektstruktur

```
SEP3/
├── client/          # Blazor-klient (C#)
├── logic-server/    # Spring Boot (Java)
├── data-server/     # .NET dataserver (C#)
├── proto/           # Delte .proto-filer til gRPC
├── docs/            # Projektbeskrivelse, diagrammer, rapport
└── README.md
```

## Kom i gang

### Forudsætninger

- Java JDK 21 eller nyere
- .NET SDK 8.0 eller nyere
- PostgreSQL 16 eller nyere
- Git

### Klon projektet

```bash
git clone https://github.com/TarikMaarouf/SEP3.git
cd SEP3
```

### Opsæt database

```bash
# TODO: indsæt kommando eller script til oprettelse af database og skema
```

### Kør systemet lokalt

Start komponenterne i denne rækkefølge, hver i sit terminalvindue.

```bash
# 1. Dataserver
cd data-server
dotnet run

# 2. Logikserver
cd logic-server
./mvnw spring-boot:run

# 3. Klient
cd client
dotnet run
```

Klienten er derefter tilgængelig på `http://localhost:XXXX`. <!-- TODO: indsæt korrekt port -->

### Konfiguration

Lokale indstillinger som databaseforbindelse lægges i filer, der ikke er versionsstyrede. Se `.gitignore`. Opret dem ud fra eksempelfilerne i hver mappe.

## Arbejdsgang i Git

Vi arbejder ikke direkte på `main`.

1. Hent seneste ændringer: `git pull`
2. Opret en branch til opgaven: `git switch -c feature/kort-beskrivelse`
3. Commit undervejs med beskrivende beskeder
4. Push branchen: `git push -u origin feature/kort-beskrivelse`
5. Opret en pull request på GitHub
6. En anden i gruppen reviewer og merger

### Navngivning af branches

| Præfiks | Anvendes til |
|---|---|
| `feature/` | Ny funktionalitet |
| `fix/` | Fejlrettelser |
| `docs/` | Rapport og dokumentation |
| `refactor/` | Omstrukturering uden ændret adfærd |

### Commit-beskeder

Skrives i imperativ form på dansk eller engelsk, konsekvent inden for samme sprog. Eksempel: `Tilfoej validering af overlappende vagter`.

## Udviklingsmetode

<!-- TODO: beskriv den valgte metode, når gruppen har besluttet den -->
Projektet gennemføres efter en iterativ udviklingsmetode med korte sprints og et fast ugentligt gruppemøde. Opgaver styres i GitHub Projects.

## Dokumentation

| Dokument | Placering |
|---|---|
| Projektbeskrivelse | `docs/` |
| Projektrapport | `docs/` |
| Diagrammer | `docs/diagrams/` |

## Gruppen

| Navn | GitHub |
|---|---|
| Mehmet Sahin | [@MehmetSoftwares](https://github.com/MehmetSoftwares) |
| Tarik Maarouf | [@TarikMaarouf](https://github.com/TarikMaarouf) |
| Chadi |

Vejleder: 

## Status

Projektet er under udvikling. Funktionalitet og struktur ændrer sig løbende frem mod aflevering.
