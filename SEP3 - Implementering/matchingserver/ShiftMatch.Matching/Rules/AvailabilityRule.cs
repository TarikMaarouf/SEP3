using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Rules;

// D2: the substitute's availability must cover the whole time range of the shift, possibly with several time ranges in a row (DD3).
public class AvailabilityRule : IRule
{
    public bool Apply(Shift shift, Substitute substitute, Assessment assessment)
    {
        assessment.AvailableForWholeShift = TimeRangeCalculator.Covers(substitute.Availability, shift.TimeRange);
        return assessment.AvailableForWholeShift;
    }
}
