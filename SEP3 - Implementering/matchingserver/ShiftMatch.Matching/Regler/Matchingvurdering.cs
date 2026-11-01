using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Regler;

// En vikar er relevant, hvis alle regler er opfyldt (D1, D2).
public class Matchingvurdering
{
    private readonly IReadOnlyList<IRegel> regler;

    public Matchingvurdering(IEnumerable<IRegel> regler)
    {
        this.regler = regler.ToList();
    }

    public Vurdering Vurder(Vagt vagt, Vikar vikar)
    {
        var vurdering = new Vurdering { VagtId = vagt.Id, VikarId = vikar.Id };
        var relevant = true;
        foreach (var regel in regler)
        {
            // alle regler anvendes, så vurderingen altid er fuldt udfyldt
            relevant &= regel.Anvend(vagt, vikar, vurdering);
        }
        vurdering.Relevant = relevant;
        return vurdering;
    }
}
