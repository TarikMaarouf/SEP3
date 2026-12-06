using ShiftMatch.TestSupport;
using static Microsoft.Playwright.Assertions;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.AcceptanceTests;

// Acceptance tests for user stories US-4.1 to US-5.4 (analysis document sections 2.6 and 2.7)
public class ApplicationTests : AcceptanceTest
{
    public ApplicationTests(BrowserFixture fixture) : base(fixture)
    {
    }

    [Fact]
    public async Task US_4_1_AK1_to_AK3_apply_for_a_shift()
    {
        var employer = await Api.NewUser("EMPLOYER", "Ansøg skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Ansøg vikar");
        var other = await Api.NewUser("SUBSTITUTE", "Får vagten");
        var shift = await Api.CreateShift(employer, Day(4, 8), Day(4, 12), "Ansøg");
        var taken = await Api.CreateShift(employer, Day(4, 13), Day(4, 15), "Optaget");

        await LogIn(substitute);
        await Open($"/substitute/shifts/{shift}");

        // AK1: the application is registered with status pending
        await Test("apply").ClickAsync();
        await ExpectText(Test("applied"), "afventer");

        // AK2: the shift shows the application, so the substitute cannot apply again
        // (the logic server also rejects a second application with ALREADY_APPLIED, see SystemTests)
        await Page.ReloadAsync();
        await ExpectText(Test("my-status"), "afventer");
        await Expect(Test("apply")).ToHaveCountAsync(0);

        // AK3: a shift that is no longer open is rejected
        await Api.Approve(employer, await Api.Apply(other, taken));
        await Open($"/substitute/shifts/{taken}");
        await Test("apply").ClickAsync();
        await ExpectText(Test("error"), "ikke længere ledig");
    }

    [Fact]
    public async Task US_4_2_AK1_and_AK2_overlapping_and_back_to_back_shifts()
    {
        var employer = await Api.NewUser("EMPLOYER", "Overlap skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Overlap vikar");
        await Api.Approve(employer, await Api.Apply(substitute, await Api.CreateShift(employer, Day(5, 8), Day(5, 12), "Tildelt")));
        var overlapping = await Api.CreateShift(employer, Day(5, 10), Day(5, 14), "Overlapper");
        var backToBack = await Api.CreateShift(employer, Day(5, 12), Day(5, 15), "I forlængelse");

        await LogIn(substitute);

        // AK1: a shift overlapping the assigned shift is rejected with a message about the overlap
        await Open($"/substitute/shifts/{overlapping}");
        await Test("apply").ClickAsync();
        await ExpectText(Test("error"), "overlapper");

        // AK2: a shift starting exactly when the assigned shift ends is registered (D3)
        await Open($"/substitute/shifts/{backToBack}");
        await Test("apply").ClickAsync();
        await ExpectText(Test("applied"), "afventer");
    }

    [Fact]
    public async Task US_4_3_AK1_to_AK3_follow_own_applications_and_upcoming_shifts()
    {
        var employer = await Api.NewUser("EMPLOYER", "Status skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Status vikar");
        var pendingShift = await Api.CreateShift(employer, Day(6, 8), Day(6, 10), "Afventende vagt");
        var approvedShift = await Api.CreateShift(employer, Day(6, 11), Day(6, 13), "Godkendt vagt");
        var rejectedShift = await Api.CreateShift(employer, Day(6, 14), Day(6, 16), "Afvist vagt");
        await Api.Apply(substitute, pendingShift);
        await Api.Approve(employer, await Api.Apply(substitute, approvedShift));
        var rejected = await Api.Apply(substitute, rejectedShift);
        await Api.Send(HttpMethod.Post, $"api/applications/{rejected}/rejection", employer.Token);

        await LogIn(substitute);

        // AK1 and AK2: each application with its (updated) status
        await Menu("Mine ansøgninger");
        await ExpectText(Test("application").Filter(new() { HasText = "Afventende vagt" }), "Afventer");
        await ExpectText(Test("application").Filter(new() { HasText = "Godkendt vagt" }), "Godkendt");
        await ExpectText(Test("application").Filter(new() { HasText = "Afvist vagt" }), "Afvist");

        // AK3: the assigned shift with time range and employer
        await Menu("Kommende vagter");
        await Expect(Test("upcoming")).ToHaveCountAsync(1);
        await ExpectText(Test("upcoming"), "Godkendt vagt");
        await ExpectText(Test("upcoming"), "11:00 - 13:00");
        await ExpectText(Test("upcoming"), "Status skole");
    }

    [Fact]
    public async Task US_5_1_AK1_AK2_and_US_5_2_AK1_AK2_relevant_applicants_and_the_reason()
    {
        var (employer, shift) = await ShiftWithApplicants();

        await LogIn(employer);
        await Open($"/employer/shifts/{shift}/applicants");

        // US-5.1 AK1: the relevant applicant is marked and shown first
        await Expect(Test("applicant")).ToHaveCountAsync(2);
        await ExpectText(Test("applicant").First, "Relevant Rikke");
        await ExpectText(Test("applicant").First.Locator("[data-test=relevance]"), "Relevant");
        // US-5.1 AK2: the other applicant is still shown, but marked as not relevant (D6)
        await ExpectText(Test("applicant").Nth(1).Locator("[data-test=relevance]"), "Ikke relevant");

        // US-5.2 AK1 and AK2: for each requirement whether it is met, and whether the availability covers the shift
        await Test("applicant").Nth(1).Locator("[data-test=assessment-button]").ClickAsync();
        var assessment = Test("applicant").Nth(1).Locator("[data-test=assessment]");
        await ExpectText(assessment.Locator("[data-test=requirement]"), "✗ dansk");
        await ExpectText(assessment.Locator("[data-test=availability]"), "Ikke tilgængelig i hele vagtens tidsrum");
    }

    [Fact]
    public async Task US_5_1_AK3_it_is_clear_when_no_applicants_are_relevant()
    {
        var employer = await Api.NewUser("EMPLOYER", "Ingen relevante skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Uden dansk");
        var shift = await Api.CreateShift(employer, Day(8, 8), Day(8, 12), "Kræver dansk", "dansk");
        await Api.Apply(substitute, shift);

        await LogIn(employer);
        await Open($"/employer/shifts/{shift}/applicants");
        await ExpectText(Test("none-relevant"), "Ingen af ansøgerne er relevante");
    }

    [Fact]
    public async Task US_5_3_AK1_AK2_AK4_approve_an_applicant_marked_as_not_relevant()
    {
        var (employer, shift) = await ShiftWithApplicants();
        await LogIn(employer);
        await Open($"/employer/shifts/{shift}/applicants");

        // AK4: the applicant marked as not relevant can be approved (D6)
        var notRelevant = Test("applicant").Filter(new() { HasText = "Ikke relevant Ib" });
        await notRelevant.Locator("[data-test=approve]").ClickAsync();

        // AK1 and AK2: the application is approved, and the other pending application is rejected
        await ExpectText(Test("message"), "Ikke relevant Ib har fået vagten");
        await ExpectText(Test("applicant").Filter(new() { HasText = "Ikke relevant Ib" }).Locator("[data-test=status]"), "Godkendt");
        await ExpectText(Test("applicant").Filter(new() { HasText = "Relevant Rikke" }).Locator("[data-test=status]"), "Afvist");
        await Menu("Mine vagter");
        await ExpectText(Test("shift").Filter(new() { HasText = "Dansk med krav" }).Locator("[data-test=status]"), "Tildelt");
    }

    [Fact]
    public async Task US_5_3_AK3_approval_is_rejected_if_the_applicant_has_got_an_overlapping_shift()
    {
        var employer = await Api.NewUser("EMPLOYER", "Langsom skole");
        var fast = await Api.NewUser("EMPLOYER", "Hurtig skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Efterspurgt vikar");
        var shift = await Api.CreateShift(employer, Day(9, 8), Day(9, 12), "Langsom vagt");
        var other = await Api.CreateShift(fast, Day(9, 10), Day(9, 14), "Hurtig vagt");
        await Api.Apply(substitute, shift);
        // Given that the applicant has meanwhile been assigned an overlapping shift
        await Api.Approve(fast, await Api.Apply(substitute, other));

        await LogIn(employer);
        await Open($"/employer/shifts/{shift}/applicants");
        await Test("approve").ClickAsync();
        await ExpectText(Test("error"), "overlapper");
    }

    [Fact]
    public async Task US_5_4_AK1_reject_an_applicant_and_the_shift_stays_open()
    {
        var (employer, shift) = await ShiftWithApplicants();
        await LogIn(employer);
        await Open($"/employer/shifts/{shift}/applicants");

        await Test("applicant").Filter(new() { HasText = "Relevant Rikke" }).Locator("[data-test=reject]").ClickAsync();

        await ExpectText(Test("applicant").Filter(new() { HasText = "Relevant Rikke" }).Locator("[data-test=status]"), "Afvist");
        await Menu("Mine vagter");
        await ExpectText(Test("shift").Filter(new() { HasText = "Dansk med krav" }).Locator("[data-test=status]"), "Ledig");
    }

    // Given a shift requiring dansk with a relevant and a not relevant applicant
    private async Task<(TestUser Employer, long Shift)> ShiftWithApplicants()
    {
        var employer = await Api.NewUser("EMPLOYER", "Ansøgere skole");
        var relevant = await Api.NewUser("SUBSTITUTE", "Relevant Rikke");
        var notRelevant = await Api.NewUser("SUBSTITUTE", "Ikke relevant Ib");
        await Api.AddCompetence(relevant, "dansk");
        await Api.AddAvailability(relevant, Day(7, 7), Day(7, 17));
        await Api.AddAvailability(notRelevant, Day(7, 10), Day(7, 17));
        var shift = await Api.CreateShift(employer, Day(7, 8), Day(7, 12), "Dansk med krav", "dansk");
        await Api.Apply(notRelevant, shift);
        await Api.Apply(relevant, shift);
        return (employer, shift);
    }
}
