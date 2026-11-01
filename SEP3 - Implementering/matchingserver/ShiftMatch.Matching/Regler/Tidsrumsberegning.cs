using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Regler;

public static class Tidsrumsberegning
{
    // Sand, hvis tidsrummene tilsammen dækker hele vagten. Tidsrum i forlængelse af hinanden tæller med (DD3).
    public static bool Daekker(IEnumerable<Tidsrum> tilgaengelighed, Tidsrum vagt)
    {
        var start = vagt.Start.ToDateTimeOffset();
        var slut = vagt.Slut.ToDateTimeOffset();
        var daekketTil = start;
        foreach (var t in tilgaengelighed.OrderBy(t => t.Start.ToDateTimeOffset()))
        {
            if (t.Start.ToDateTimeOffset() > daekketTil)
            {
                break; // hul i tilgængeligheden
            }
            var tSlut = t.Slut.ToDateTimeOffset();
            if (tSlut > daekketTil)
            {
                daekketTil = tSlut;
            }
            if (daekketTil >= slut)
            {
                return true;
            }
        }
        return daekketTil >= slut;
    }
}
