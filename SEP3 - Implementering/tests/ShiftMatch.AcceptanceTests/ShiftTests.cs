using ShiftMatch.TestSupport;
using static Microsoft.Playwright.Assertions;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.AcceptanceTests;

// Acceptance tests for user stories US-2.1 to US-3.3 (analysis document sections 2.4 and 2.5)
public class ShiftTests : AcceptanceTest
{
    public ShiftTests(BrowserFixture fixture) : base(fixture)
    {
    }

    [Fact]
    public async Task US_2_1_AK1_AK2_AK4_and_US_2_2_AK1_create_a_shift_with_required_competences()
    {
        var employer = await Api.NewUser("EMPLOYER", "Opret skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Ser vagten");
        var description = "Fysik i 8.a " + Guid.NewGuid().ToString("N")[..6];
        await LogIn(employer);
        await Menu("Opret vagt");

        // AK2: an end time before the start time is rejected
        await Fill("#date", DateValue(Day(0, 8)));
        await Fill("#from", "12:00");
        await Fill("#to", "08:00");
        await Fill("#description", description);
        await Page.ClickAsync("[data-test=create]");
        await ExpectText(Test("error"), "Sluttidspunktet skal ligge efter starttidspunktet");

        // AK1 and US-2.2 AK1: the shift is created with status open and the required competences
        await Fill("#to", "14:00");
        await Fill("[data-test=new-requirement]", "fysik");
        await Page.ClickAsync(".add-competence button");
        await Page.ClickAsync("[data-test=create]");
        await Page.WaitForURLAsync("**/employer/shifts");
        var card = Test("shift").Filter(new() { HasText = description });
        await ExpectText(card, "Ledig");
        await ExpectText(card, "Kompetencekrav: fysik");

        // AK4: a substitute then sees the shift among the open shifts
        await LogOut();
        await LogIn(substitute);
        await Menu("Ledige vagter");
        await Expect(Test("shift").Filter(new() { HasText = description })).ToHaveCountAsync(1);
    }

    [Fact]
    public async Task US_2_1_AK3_a_shift_in_the_past_is_rejected()
    {
        var employer = await Api.NewUser("EMPLOYER", "Fortid skole");
        await LogIn(employer);
        await Menu("Opret vagt");
        var yesterday = DateTimeOffset.Now.AddDays(-1);
        await Fill("#date", DateValue(yesterday));
        await Fill("#from", "08:00");
        await Fill("#to", "12:00");
        await Fill("#description", "For sent");
        await Page.ClickAsync("[data-test=create]");
        await ExpectText(Test("error"), "fortiden");
    }

    [Fact]
    public async Task US_2_2_AK2_and_US_2_3_AK1_to_AK3_overview_of_own_shifts()
    {
        var employer = await Api.NewUser("EMPLOYER", "Overblik skole");
        var other = await Api.NewUser("EMPLOYER", "Anden skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Ansøger");

        // AK3: with no shifts, a message is shown
        await LogIn(employer);
        await Menu("Mine vagter");
        await ExpectText(Test("empty"), "ikke oprettet nogen vagter");

        // Given one shift without requirements with one application, and another employer's shift
        var mine = await Api.CreateShift(employer, Day(1, 8), Day(1, 12), "Min vagt");
        await Api.Apply(substitute, mine);
        await Api.CreateShift(other, Day(1, 8), Day(1, 12), "Andens vagt");

        // AK1 and AK2: only my own shift, with status and number of applications
        await Page.ReloadAsync();
        await Expect(Test("shift")).ToHaveCountAsync(1);
        await ExpectText(Test("shift"), "Min vagt");
        await ExpectText(Test("status"), "Ledig");
        await ExpectText(Test("application-count"), "1 ansøgning");
        // US-2.2 AK2: without requirements everyone meets the requirements
        await ExpectText(Test("shift"), "Ingen kompetencekrav");
    }

    [Fact]
    public async Task US_3_1_AK1_AK2_and_US_3_2_AK1_AK2_open_shifts_and_details()
    {
        var employer = await Api.NewUser("EMPLOYER", "Detalje skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Detalje vikar");
        var assignedTo = await Api.NewUser("SUBSTITUTE", "Har fået den");
        await Api.AddCompetence(substitute, "dansk");
        var tag = Guid.NewGuid().ToString("N")[..6];
        var open = await Api.CreateShift(employer, Day(2, 8), Day(2, 12), "Ledig " + tag, "dansk", "musik");
        var assigned = await Api.CreateShift(employer, Day(2, 13), Day(2, 15), "Tildelt " + tag);
        await Api.Approve(employer, await Api.Apply(assignedTo, assigned));

        await LogIn(substitute);
        await Menu("Ledige vagter");

        // US-3.1 AK1 and AK2: the open shift is shown, the assigned one is not
        await Expect(Test("shift").Filter(new() { HasText = "Ledig " + tag })).ToHaveCountAsync(1);
        await Expect(Test("shift").Filter(new() { HasText = "Tildelt " + tag })).ToHaveCountAsync(0);

        // US-3.2 AK1: time range, description, requirements and employer are shown
        await Test("shift").Filter(new() { HasText = "Ledig " + tag }).Locator("text=Se detaljer").ClickAsync();
        await ExpectText(Page.Locator(".details-card"), "08:00 - 12:00");
        await ExpectText(Page.Locator(".details-card"), "Detalje skole");
        await ExpectText(Page.Locator(".details-card h1"), "Ledig " + tag);

        // US-3.2 AK2: which requirements I meet
        await ExpectText(Test("requirement").Filter(new() { HasText = "dansk" }), "✓");
        await ExpectText(Test("requirement").Filter(new() { HasText = "musik" }), "✗");
        Assert.True(open > 0);
    }

    [Fact]
    public async Task US_3_3_AK1_and_AK2_show_only_suitable_shifts()
    {
        var employer = await Api.NewUser("EMPLOYER", "Passer skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Passer vikar");
        await Api.AddCompetence(substitute, "engelsk");
        await Api.AddAvailability(substitute, Day(3, 7), Day(3, 13));
        var tag = Guid.NewGuid().ToString("N")[..6];
        await Api.CreateShift(employer, Day(3, 8), Day(3, 12), "Passer " + tag, "engelsk");
        await Api.CreateShift(employer, Day(3, 8), Day(3, 12), "Mangler krav " + tag, "tysk");
        await Api.CreateShift(employer, Day(3, 12), Day(3, 16), "For lang " + tag, "engelsk");

        await LogIn(substitute);
        await Menu("Ledige vagter");
        await Expect(Test("shift").Filter(new() { HasText = tag })).ToHaveCountAsync(3);

        // AK1: only shifts where I meet all requirements and am available for the whole shift (D1, D2)
        await Test("suitable-only").CheckAsync();
        await Expect(Test("shift").Filter(new() { HasText = tag })).ToHaveCountAsync(1);
        await ExpectText(Test("shift").Filter(new() { HasText = tag }), "Passer " + tag);

        // AK2: all open shifts are shown again
        await Test("suitable-only").UncheckAsync();
        await Expect(Test("shift").Filter(new() { HasText = tag })).ToHaveCountAsync(3);
    }

    [Fact]
    public async Task US_3_1_AK3_a_message_is_shown_when_the_overview_has_no_shifts()
    {
        // The shared database always has open shifts, so the empty overview is shown with the suitable view
        // for a new substitute without competences and availability. It is the same empty state on the page.
        var substitute = await Api.NewUser("SUBSTITUTE", "Tom oversigt");
        await LogIn(substitute);
        await Menu("Ledige vagter");
        await Expect(Test("shift").First).ToBeVisibleAsync(); // the full list has loaded
        await Test("suitable-only").CheckAsync();
        await ExpectText(Test("empty"), "Der er ingen ledige vagter, der passer til dig lige nu.");
        await Expect(Test("shift")).ToHaveCountAsync(0);
    }
}
