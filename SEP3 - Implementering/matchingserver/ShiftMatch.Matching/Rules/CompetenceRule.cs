using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Rules;

// D1: the substitute must have all the shift's required competences. The names are normalized by the logic server (DD2).
public class CompetenceRule : IRule
{
    public bool Apply(Shift shift, Substitute substitute, Assessment assessment)
    {
        var competences = substitute.Competences.ToHashSet();
        foreach (var required in shift.RequiredCompetences)
        {
            assessment.Requirements.Add(new RequirementResult { Competence = required, Met = competences.Contains(required) });
        }
        return assessment.Requirements.All(r => r.Met);
    }
}
