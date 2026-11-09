using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Rules;

public static class TimeRangeCalculator
{
    // True if the time ranges together cover the whole shift. Time ranges that follow on from each other count (DD3).
    public static bool Covers(IEnumerable<TimeRange> availability, TimeRange shift)
    {
        var start = shift.Start.ToDateTimeOffset();
        var end = shift.End.ToDateTimeOffset();
        var coveredUntil = start;
        foreach (var t in availability.OrderBy(t => t.Start.ToDateTimeOffset()))
        {
            if (t.Start.ToDateTimeOffset() > coveredUntil)
            {
                break; // gap in the availability
            }
            var tEnd = t.End.ToDateTimeOffset();
            if (tEnd > coveredUntil)
            {
                coveredUntil = tEnd;
            }
            if (coveredUntil >= end)
            {
                return true;
            }
        }
        return coveredUntil >= end;
    }
}
