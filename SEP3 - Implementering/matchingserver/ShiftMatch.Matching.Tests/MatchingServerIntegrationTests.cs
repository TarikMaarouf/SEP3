using Google.Protobuf.WellKnownTypes;
using Grpc.Net.Client;
using Microsoft.AspNetCore.Mvc.Testing;
using ShiftMatch.Matching.Grpc;

namespace ShiftMatch.Matching.Tests;

// Integration tests of the matching server: the real gRPC service with the real rules is started in memory,
// and it is called over HTTP/2 with a client generated from the same matching.proto as the logic server uses.
public class MatchingServerIntegrationTests : IClassFixture<WebApplicationFactory<Program>>
{
    private static readonly DateTimeOffset Day = new(2026, 11, 10, 0, 0, 0, TimeSpan.FromHours(1));
    private readonly MatchingService.MatchingServiceClient client;

    public MatchingServerIntegrationTests(WebApplicationFactory<Program> factory)
    {
        var channel = GrpcChannel.ForAddress(factory.Server.BaseAddress,
            new GrpcChannelOptions { HttpHandler = factory.Server.CreateHandler() });
        client = new MatchingService.MatchingServiceClient(channel);
    }

    private static TimeRange Time(int fromHour, int toHour) => new()
    {
        Start = Timestamp.FromDateTimeOffset(Day.AddHours(fromHour)),
        End = Timestamp.FromDateTimeOffset(Day.AddHours(toHour)),
    };

    private static Substitute Substitute(long id, string[] competences, params TimeRange[] availability)
    {
        var substitute = new Substitute { Id = id };
        substitute.Competences.AddRange(competences);
        substitute.Availability.AddRange(availability);
        return substitute;
    }

    [Fact]
    public async Task AssessApplicants_returns_one_assessment_per_applicant_with_the_test_data_from_the_demo()
    {
        var request = new ApplicantsRequest
        {
            Shift = new Shift { Id = 1, TimeRange = Time(8, 12), RequiredCompetences = { "dansk", "børneattest" } },
            Substitutes =
            {
                Substitute(2, new[] { "dansk", "børneattest" }, Time(7, 17)),  // Anna: relevant
                Substitute(3, new[] { "børneattest" }, Time(7, 17)),           // Bo: lacks dansk (D1)
                Substitute(4, new[] { "dansk", "børneattest" }, Time(10, 17)), // Cecilie: available too late (D2)
            },
        };

        var response = await client.AssessApplicantsAsync(request);

        Assert.Equal(3, response.Assessments.Count);
        var bySubstitute = response.Assessments.ToDictionary(a => a.SubstituteId);
        Assert.True(bySubstitute[2].Relevant);
        Assert.False(bySubstitute[3].Relevant);
        Assert.False(bySubstitute[3].Requirements.Single(r => r.Competence == "dansk").Met);
        Assert.False(bySubstitute[4].Relevant);
        Assert.False(bySubstitute[4].AvailableForWholeShift);
        Assert.All(response.Assessments, a => Assert.Equal(1, a.ShiftId));
    }

    [Fact]
    public async Task AssessShifts_returns_one_assessment_per_shift_for_the_substitute()
    {
        var request = new ShiftsRequest
        {
            Substitute = Substitute(2, new[] { "dansk" }, Time(7, 12)),
            Shifts =
            {
                new Shift { Id = 1, TimeRange = Time(8, 12), RequiredCompetences = { "dansk" } },  // fits
                new Shift { Id = 2, TimeRange = Time(8, 14), RequiredCompetences = { "dansk" } },  // too long
                new Shift { Id = 3, TimeRange = Time(8, 10), RequiredCompetences = { "engelsk" } }, // lacks engelsk
            },
        };

        var response = await client.AssessShiftsAsync(request);

        Assert.Equal(new long[] { 1 }, response.Assessments.Where(a => a.Relevant).Select(a => a.ShiftId));
        Assert.All(response.Assessments, a => Assert.Equal(2, a.SubstituteId));
    }

    [Fact]
    public async Task An_empty_request_gives_an_empty_response()
    {
        var response = await client.AssessApplicantsAsync(new ApplicantsRequest { Shift = new Shift { Id = 1, TimeRange = Time(8, 12) } });
        Assert.Empty(response.Assessments);
    }
}
