using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Rules;

// A substitute is relevant if all rules are met (D1, D2).
public class MatchingAssessor
{
    private readonly IReadOnlyList<IRule> rules;

    public MatchingAssessor(IEnumerable<IRule> rules)
    {
        this.rules = rules.ToList();
    }

    public Assessment Assess(Shift shift, Substitute substitute)
    {
        var assessment = new Assessment { ShiftId = shift.Id, SubstituteId = substitute.Id };
        var relevant = true;
        foreach (var rule in rules)
        {
            // all rules are applied, so the assessment is always filled in completely
            relevant &= rule.Apply(shift, substitute, assessment);
        }
        assessment.Relevant = relevant;
        return assessment;
    }
}
