using ShiftMatch.TestSupport;
using static Microsoft.Playwright.Assertions;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.AcceptanceTests;

// Acceptance tests for the Match pages, which show the same system operations as cards:
// the substitute's cards are the shifts that fit (US-3.3), ♥ applies (US-4.1),
// the school's cards are its applicants (US-5.1, US-5.2), and ♥ approves (US-5.3)
public class MatchTests : AcceptanceTest
{
    public MatchTests(BrowserFixture fixture) : base(fixture)
    {
    }

    [Fact]
    public async Task A_substitute_sees_only_suitable_shifts_and_applies_with_a_heart()
    {
        var school = await Api.NewUser("EMPLOYER", "Match skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Match vikar");
        // the competence is unique for the run, so shifts from earlier runs in the same database do not fit too
        var tag = Guid.NewGuid().ToString("N")[..6];
        var sport = "idræt-" + tag;
        await Api.AddCompetence(substitute, sport);
        await Api.AddAvailability(substitute, Day(11, 7), Day(11, 17));
        await Api.CreateShift(school, Day(11, 8), Day(11, 12), "Idræt " + tag, sport);
        await Api.CreateShift(school, Day(11, 8), Day(11, 12), "Fysik " + tag, "fysik-" + tag);

        await LogIn(substitute);
        await Open("/substitute/match");

        // only the shift that fits is shown, with the reason (D1, D2)
        await ExpectText(Test("match-title"), "Idræt " + tag);
        await ExpectText(Test("match-card"), "✓ " + sport);
        await ExpectText(Test("match-card"), "1 af 1");

        // ♥ applies for the shift, which then waits for the school
        await Test("like").ClickAsync();
        await ExpectText(Test("toast"), "Du har ansøgt");
        await ExpectText(Test("waiting-row"), "Idræt " + tag);
        await Expect(Test("no-more")).ToBeVisibleAsync();
    }

    [Fact]
    public async Task A_school_approves_an_applicant_with_a_heart_and_it_is_a_match()
    {
        var school = await Api.NewUser("EMPLOYER", "Hjerte skole");
        var chosen = await Api.NewUser("SUBSTITUTE", "Valgt Vikar");
        var other = await Api.NewUser("SUBSTITUTE", "Anden Vikar");
        await Api.AddCompetence(chosen, "musik");
        await Api.AddAvailability(chosen, Day(12, 7), Day(12, 17));
        var shift = await Api.CreateShift(school, Day(12, 8), Day(12, 12), "Musik i 3.a", "musik");
        await Api.Apply(other, shift);
        await Api.Apply(chosen, shift);

        await LogIn(school);
        await Open("/employer/match");

        // the relevant applicant comes first, with the reason
        await ExpectText(Test("match-title"), "Valgt Vikar");
        await ExpectText(Test("relevance"), "Relevant");

        // ♥ approves: it is a match, and the other applicant is rejected (US-5.3 AK2)
        await Test("like").ClickAsync();
        await ExpectText(Test("its-a-match"), "Valgt Vikar har fået vagten Musik i 3.a");
        await ExpectText(Test("its-a-match"), "1 andre ansøgere");
        await Test("its-a-match").ClickAsync();
        await ExpectText(Test("match-row"), "Valgt Vikar");
        await Expect(Test("no-more")).ToBeVisibleAsync();
    }
}
