using Grpc.Core;
using ShiftMatch.Matching.Grpc;
using ShiftMatch.Matching.Regler;

namespace ShiftMatch.Matching.Services;

// Implementerer kontrakten i matching.proto. Serveren har ingen database og får alle data i kaldet.
public class MatchingServiceImpl : MatchingService.MatchingServiceBase
{
    private readonly Matchingvurdering matchingvurdering;
    private readonly ILogger<MatchingServiceImpl> log;

    public MatchingServiceImpl(Matchingvurdering matchingvurdering, ILogger<MatchingServiceImpl> log)
    {
        this.matchingvurdering = matchingvurdering;
        this.log = log;
    }

    public override Task<VurderingsSvar> VurderAnsoegere(AnsoegerAnmodning anmodning, ServerCallContext kontekst)
    {
        log.LogInformation("VurderAnsoegere: vagt {VagtId} med {Antal} ansøgere", anmodning.Vagt.Id, anmodning.Vikarer.Count);
        var svar = new VurderingsSvar();
        svar.Vurderinger.AddRange(anmodning.Vikarer.Select(vikar => matchingvurdering.Vurder(anmodning.Vagt, vikar)));
        return Task.FromResult(svar);
    }

    public override Task<VurderingsSvar> VurderVagter(VagtAnmodning anmodning, ServerCallContext kontekst)
    {
        log.LogInformation("VurderVagter: vikar {VikarId} og {Antal} vagter", anmodning.Vikar.Id, anmodning.Vagter.Count);
        var svar = new VurderingsSvar();
        svar.Vurderinger.AddRange(anmodning.Vagter.Select(vagt => matchingvurdering.Vurder(vagt, anmodning.Vikar)));
        return Task.FromResult(svar);
    }
}
