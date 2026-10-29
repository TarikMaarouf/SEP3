using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Regler;

// En regel udfylder sin del af vurderingen og returnerer, om vikaren opfylder reglen.
public interface IRegel
{
    bool Anvend(Vagt vagt, Vikar vikar, Vurdering vurdering);
}
