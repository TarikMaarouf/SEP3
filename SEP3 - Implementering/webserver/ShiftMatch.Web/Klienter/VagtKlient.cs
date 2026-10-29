using ShiftMatch.Web.Modeller;

namespace ShiftMatch.Web.Klienter;

public class VagtKlient : ApiKlient
{
    public VagtKlient(HttpClient http) : base(http)
    {
    }

    public Task<List<EgenVagt>> HentEgneVagterAsync() => Hent<List<EgenVagt>>("api/vagter/egne");
}
