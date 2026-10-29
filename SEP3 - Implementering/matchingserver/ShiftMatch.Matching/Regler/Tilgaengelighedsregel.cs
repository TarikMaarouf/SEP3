using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Regler;

// D2: vikarens tilgængelighed skal dække hele vagtens tidsrum, gerne med flere tidsrum i træk (DD3).
public class Tilgaengelighedsregel : IRegel
{
    public bool Anvend(Vagt vagt, Vikar vikar, Vurdering vurdering)
    {
        vurdering.TilgaengeligIHeleVagten = Tidsrumsberegning.Daekker(vikar.Tilgaengelighed, vagt.Tidsrum);
        return vurdering.TilgaengeligIHeleVagten;
    }
}
