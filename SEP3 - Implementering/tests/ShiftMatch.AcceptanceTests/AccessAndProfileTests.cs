using Microsoft.Playwright;
using ShiftMatch.TestSupport;
using static Microsoft.Playwright.Assertions;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.AcceptanceTests;

// Acceptance tests for user stories US-1.1 to US-1.4 (analysis document section 2.3).
// Each test is named after the user story and the acceptance criteria (AK) it checks.
public class AccessAndProfileTests : AcceptanceTest
{
    public AccessAndProfileTests(BrowserFixture fixture) : base(fixture)
    {
    }

    [Fact]
    public async Task US_1_1_AK1_create_account_with_the_chosen_role()
    {
        // Given that I do not have an account
        var email = UniqueEmail("ny-vikar");
        await Open("/");

        // When I enter name, e-mail and password and choose the role substitute
        await Fill("#name", "Nanna Ny");
        await Fill("#email", email);
        await Fill("#password", Password);
        await Fill("#repeat", Password);
        await Page.CheckAsync("input[value=SUBSTITUTE]");
        await Page.CheckAsync("#terms");
        await Page.ClickAsync("button[type=submit]");

        // Then the account is created with the role, and I get the substitute pages
        await Page.WaitForURLAsync("**/substitute/dashboard");
        await ExpectText(Test("user-name"), "Nanna Ny");
        await ExpectText(Test("user-role"), "Vikar");
    }

    [Fact]
    public async Task US_1_1_AK2_and_AK3_existing_e_mail_and_missing_field_are_rejected()
    {
        var existing = await Api.NewUser("EMPLOYER", "Findes allerede");
        await Open("/");
        await Fill("#email", existing.Email);
        await Fill("#password", Password);
        await Fill("#repeat", Password);
        await Page.CheckAsync("input[value=EMPLOYER]");
        await Page.CheckAsync("#terms");

        // AK3: the name is missing, and the message says which field
        await Page.ClickAsync("button[type=submit]");
        await ExpectText(Test("error"), "Navn");

        // AK2: the e-mail is already registered
        await Fill("#name", "Ny skole");
        await Page.ClickAsync("button[type=submit]");
        await ExpectText(Test("error"), "findes allerede en konto");
        await Expect(Page).ToHaveURLAsync(WebUrl + "/");
    }

    [Fact]
    public async Task US_1_2_AK1_and_AK2_log_in_with_correct_and_wrong_details()
    {
        var employer = await Api.NewUser("EMPLOYER", "Login skole");

        // AK2: wrong password and unknown e-mail give the same message (NFR-01)
        await Open("/login");
        await Fill("#email", employer.Email);
        await Fill("#password", "forkert");
        await Page.ClickAsync("button[type=submit]");
        await ExpectText(Test("error"), "Forkert e-mail eller adgangskode");
        await Fill("#email", UniqueEmail("ukendt"));
        await Page.ClickAsync("button[type=submit]");
        await ExpectText(Test("error"), "Forkert e-mail eller adgangskode");

        // AK1: correct details give the functions of the role
        await LogIn(employer);
        await Expect(Page).ToHaveURLAsync(WebUrl + "/employer/dashboard");
        await Expect(Page.Locator(".sidebar nav")).ToContainTextAsync("Opret vagt");
    }

    [Fact]
    public async Task US_1_2_AK3_a_substitute_cannot_use_the_employers_functions()
    {
        // Given that I am logged in as a substitute
        var substitute = await Api.NewUser("SUBSTITUTE", "Rolle vikar");
        await LogIn(substitute);

        // When I try to open a page that belongs to the employer
        await Open("/employer/create-shift");

        // Then it is rejected, and I am sent to my own pages. The logic server also rejects the call (WRONG_ROLE).
        await Page.WaitForURLAsync("**/substitute/dashboard");
        Assert.Equal("WRONG_ROLE", (await Api.Send(HttpMethod.Get, "api/shifts/own", substitute.Token)).ErrorCode);
    }

    [Fact]
    public async Task US_1_3_AK1_to_AK3_register_and_remove_competences()
    {
        var substitute = await Api.NewUser("SUBSTITUTE", "Kompetence vikar");
        await LogIn(substitute);
        await Menu("Profil");

        // AK1: the competence is saved and shown on the profile
        await Fill("[data-test=new-competence]", "Børneattest");
        await Page.ClickAsync(".add-competence button");
        await ExpectText(Test("competences"), "børneattest");

        // AK2: the same competence is not registered twice
        await Fill("[data-test=new-competence]", " BØRNEATTEST ");
        await Page.ClickAsync(".add-competence button");
        await ExpectText(Test("error"), "allerede registreret");
        await Expect(Test("competence")).ToHaveCountAsync(1);

        // AK3: a removed competence is gone from the profile (the system test checks the assessment)
        await Page.ClickAsync("[data-test=competence] button");
        await Expect(Test("competence")).ToHaveCountAsync(0);
    }

    [Fact]
    public async Task US_1_4_AK1_and_AK2_register_availability()
    {
        var substitute = await Api.NewUser("SUBSTITUTE", "Tid vikar");
        await LogIn(substitute);
        await Menu("Profil");

        // AK2: an end time before the start time is rejected with a message
        await Fill("#from-date", DateValue(Day(0, 8)));
        await Fill("#from-time", "16:00");
        await Fill("#to-date", DateValue(Day(0, 8)));
        await Fill("#to-time", "08:00");
        await Page.ClickAsync("[data-test=add-availability]");
        await ExpectText(Test("error"), "Sluttidspunktet skal ligge efter starttidspunktet");

        // AK1: a valid time range is saved as availability
        await Fill("#from-time", "08:00");
        await Fill("#to-time", "16:00");
        await Page.ClickAsync("[data-test=add-availability]");
        await Expect(Test("time-range")).ToHaveCountAsync(1);
        await ExpectText(Test("time-range"), "08:00 - 16:00");
    }
}
