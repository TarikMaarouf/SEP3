using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Rules;

// A rule fills in its part of the assessment and returns whether the substitute meets the rule.
public interface IRule
{
    bool Apply(Shift shift, Substitute substitute, Assessment assessment);
}
