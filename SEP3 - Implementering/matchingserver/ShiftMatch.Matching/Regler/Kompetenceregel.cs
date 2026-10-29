using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Regler;

// D1: vikaren skal have alle vagtens kompetencekrav. Navnene er normaliseret af logikserveren (DD2).
public class Kompetenceregel : IRegel
{
    public bool Anvend(Vagt vagt, Vikar vikar, Vurdering vurdering)
    {
        var kompetencer = vikar.Kompetencer.ToHashSet();
        foreach (var krav in vagt.Kompetencekrav)
        {
            vurdering.Krav.Add(new KravResultat { Kompetence = krav, Opfyldt = kompetencer.Contains(krav) });
        }
        return vurdering.Krav.All(k => k.Opfyldt);
    }
}
