using Google.Protobuf.WellKnownTypes;
using ShiftMatch.Matching.Grpc;
using ShiftMatch.Matching.Regler;

namespace ShiftMatch.Matching.Tests;

// Unit tests af reglerne (PB 4.5). Navnene henviser til beslutningerne i analysen og designet.
public class MatchingvurderingTests
{
    private static readonly DateTimeOffset Dag = new(2026, 11, 10, 0, 0, 0, TimeSpan.FromHours(1));

    private static Tidsrum Tid(int fraTime, int tilTime) => new()
    {
        Start = Timestamp.FromDateTimeOffset(Dag.AddHours(fraTime)),
        Slut = Timestamp.FromDateTimeOffset(Dag.AddHours(tilTime)),
    };

    private static Vagt DanskVagt() => new() { Id = 1, Tidsrum = Tid(8, 12), Kompetencekrav = { "dansk", "børneattest" } };

    private static Vikar Vikar(string[] kompetencer, params Tidsrum[] tilgaengelighed)
    {
        var vikar = new Vikar { Id = 2 };
        vikar.Kompetencer.AddRange(kompetencer);
        vikar.Tilgaengelighed.AddRange(tilgaengelighed);
        return vikar;
    }

    private static readonly Matchingvurdering Vurdering = new(new IRegel[] { new Kompetenceregel(), new Tilgaengelighedsregel() });

    [Fact]
    public void Relevant_naar_alle_krav_er_opfyldt_og_vikaren_er_tilgaengelig()
    {
        var v = Vurdering.Vurder(DanskVagt(), Vikar(new[] { "dansk", "børneattest" }, Tid(7, 17)));
        Assert.True(v.Relevant);
        Assert.All(v.Krav, k => Assert.True(k.Opfyldt));
    }

    [Fact]
    public void D1_ikke_relevant_naar_et_kompetencekrav_mangler()
    {
        var v = Vurdering.Vurder(DanskVagt(), Vikar(new[] { "børneattest" }, Tid(7, 17)));
        Assert.False(v.Relevant);
        Assert.False(v.Krav.Single(k => k.Kompetence == "dansk").Opfyldt);
        Assert.True(v.TilgaengeligIHeleVagten);
    }

    [Fact]
    public void D2_ikke_relevant_naar_tilgaengeligheden_kun_daekker_en_del_af_vagten()
    {
        var v = Vurdering.Vurder(DanskVagt(), Vikar(new[] { "dansk", "børneattest" }, Tid(10, 17)));
        Assert.False(v.Relevant);
        Assert.False(v.TilgaengeligIHeleVagten);
    }

    [Fact]
    public void DD3_tidsrum_i_forlaengelse_af_hinanden_daekker_vagten()
    {
        Assert.True(Tidsrumsberegning.Daekker(new[] { Tid(10, 12), Tid(7, 10) }, Tid(8, 12)));
    }

    [Fact]
    public void DD3_et_hul_mellem_tidsrummene_daekker_ikke_vagten()
    {
        Assert.False(Tidsrumsberegning.Daekker(new[] { Tid(7, 9), Tid(10, 12) }, Tid(8, 12)));
    }

    [Fact]
    public void En_vagt_uden_kompetencekrav_kan_alle_opfylde()
    {
        var vagt = new Vagt { Id = 1, Tidsrum = Tid(8, 12) };
        Assert.True(Vurdering.Vurder(vagt, Vikar(Array.Empty<string>(), Tid(8, 12))).Relevant);
    }
}
