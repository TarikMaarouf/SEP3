using Google.Protobuf.WellKnownTypes;
using ShiftMatch.Matching.Grpc;
using ShiftMatch.Matching.Rules;

namespace ShiftMatch.Matching.Tests;

// Unit tests of the rules (PB 4.5). The names refer to the decisions in the analysis and the design.
public class MatchingAssessorTests
{
    private static readonly DateTimeOffset Day = new(2026, 11, 10, 0, 0, 0, TimeSpan.FromHours(1));

    private static TimeRange Time(int fromHour, int toHour) => new()
    {
        Start = Timestamp.FromDateTimeOffset(Day.AddHours(fromHour)),
        End = Timestamp.FromDateTimeOffset(Day.AddHours(toHour)),
    };

    // the competence names are data entered by the users and are therefore in Danish
    private static Shift DanishShift() => new() { Id = 1, TimeRange = Time(8, 12), RequiredCompetences = { "dansk", "børneattest" } };

    private static Substitute Substitute(string[] competences, params TimeRange[] availability)
    {
        var substitute = new Substitute { Id = 2 };
        substitute.Competences.AddRange(competences);
        substitute.Availability.AddRange(availability);
        return substitute;
    }

    private static readonly MatchingAssessor Assessor = new(new IRule[] { new CompetenceRule(), new AvailabilityRule() });

    [Fact]
    public void Relevant_when_all_requirements_are_met_and_the_substitute_is_available()
    {
        var a = Assessor.Assess(DanishShift(), Substitute(new[] { "dansk", "børneattest" }, Time(7, 17)));
        Assert.True(a.Relevant);
        Assert.All(a.Requirements, r => Assert.True(r.Met));
    }

    [Fact]
    public void D1_not_relevant_when_a_required_competence_is_missing()
    {
        var a = Assessor.Assess(DanishShift(), Substitute(new[] { "børneattest" }, Time(7, 17)));
        Assert.False(a.Relevant);
        Assert.False(a.Requirements.Single(r => r.Competence == "dansk").Met);
        Assert.True(a.AvailableForWholeShift);
    }

    [Fact]
    public void D2_not_relevant_when_the_availability_only_covers_part_of_the_shift()
    {
        var a = Assessor.Assess(DanishShift(), Substitute(new[] { "dansk", "børneattest" }, Time(10, 17)));
        Assert.False(a.Relevant);
        Assert.False(a.AvailableForWholeShift);
    }

    [Fact]
    public void DD3_time_ranges_following_on_from_each_other_cover_the_shift()
    {
        Assert.True(TimeRangeCalculator.Covers(new[] { Time(10, 12), Time(7, 10) }, Time(8, 12)));
    }

    [Fact]
    public void DD3_a_gap_between_the_time_ranges_does_not_cover_the_shift()
    {
        Assert.False(TimeRangeCalculator.Covers(new[] { Time(7, 9), Time(10, 12) }, Time(8, 12)));
    }

    [Fact]
    public void Everyone_can_meet_a_shift_without_required_competences()
    {
        var shift = new Shift { Id = 1, TimeRange = Time(8, 12) };
        Assert.True(Assessor.Assess(shift, Substitute(Array.Empty<string>(), Time(8, 12))).Relevant);
    }
}
