using System.Net.Http.Json;
using ShiftMatch.Web.Modeller;

namespace ShiftMatch.Web.Klienter;

// Fælles basisklasse for klienterne til logikserverens REST API (designdokumentet afsnit 4.5)
public abstract class ApiKlient
{
    protected readonly HttpClient http;

    protected ApiKlient(HttpClient http)
    {
        this.http = http;
    }

    protected async Task<T> Hent<T>(string sti)
    {
        HttpResponseMessage svar;
        try
        {
            svar = await http.GetAsync(sti);
        }
        catch (HttpRequestException)
        {
            throw new ApiFejl("LOGIKSERVER_UTILGAENGELIG", "Logikserveren svarer ikke.");
        }
        if (!svar.IsSuccessStatusCode)
        {
            // fejlsvar har et Fejl-objekt med kode og besked (designdokumentet afsnit 3.6)
            var fejl = await svar.Content.ReadFromJsonAsync<Fejl>();
            throw new ApiFejl(fejl?.Kode ?? "UKENDT", fejl?.Besked ?? "Der opstod en fejl.");
        }
        return (await svar.Content.ReadFromJsonAsync<T>())!;
    }
}

public class ApiFejl : Exception
{
    public string Kode { get; }
    public string Besked { get; }

    public ApiFejl(string kode, string besked) : base(besked)
    {
        Kode = kode;
        Besked = besked;
    }
}
