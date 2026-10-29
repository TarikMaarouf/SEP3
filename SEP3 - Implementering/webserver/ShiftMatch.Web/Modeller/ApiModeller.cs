namespace ShiftMatch.Web.Modeller;

// Dataobjekterne fra designdokumentet afsnit 3.5, som logikserveren sender som JSON

public record EgenVagt(long Id, DateTimeOffset Start, DateTimeOffset Slut, string Beskrivelse, string Status,
    string Arbejdsgiver, List<string> Kompetencekrav, int AntalAnsoegninger);

// Ansøgere i kontrakten. Klassen hedder AnsoegereSvar, da en egenskab i C# ikke må hedde det samme som klassen.
public record AnsoegereSvar(bool IngenRelevante, List<Ansoeger> Ansoegere);

public record Ansoeger(long AnsoegningId, VikarRef Vikar, string Status, bool Relevant);

public record VikarRef(long Id, string Navn);

public record Fejl(string Kode, string Besked);
