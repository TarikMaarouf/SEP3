using ShiftMatch.Web.Modeller;

namespace ShiftMatch.Web.Klienter;

public class AnsoegningKlient : ApiKlient
{
    public AnsoegningKlient(HttpClient http) : base(http)
    {
    }

    public Task<AnsoegereSvar> HentAnsoegereAsync(long vagtId) => Hent<AnsoegereSvar>($"api/vagter/{vagtId}/ansoegninger");
}
