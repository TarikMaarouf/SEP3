using ShiftMatch.TestSupport;
using static Microsoft.Playwright.Assertions;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.AcceptanceTests;

// Acceptance tests for the dashboards: notifications in the bell (FR-20), the week calendar (FR-21) and
// the messages between the school and the substitute on an assigned shift (FR-19)
public class CalendarAndMessageTests : AcceptanceTest
{
    public CalendarAndMessageTests(BrowserFixture fixture) : base(fixture)
    {
    }

    [Fact]
    public async Task Given_a_match_when_the_substitute_opens_the_dashboard_then_the_notification_and_the_shift_in_the_calendar_are_shown()
    {
        var school = await Api.NewUser("EMPLOYER", "Kalender Skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Kalender Vikar");
        var tag = Guid.NewGuid().ToString("N")[..6];
        var shift = await Api.CreateShift(school, Day(13, 9), Day(13, 12), "Billedkunst " + tag);
        await Api.Approve(school, await Api.Apply(substitute, shift));

        await LogIn(substitute);

        // the red number on the bell, and the notification in the bell's list
        await ExpectText(Test("unread-count"), "1");
        await Test("bell").ClickAsync();
        await ExpectText(Test("notification").First, "Du har fået vagten Billedkunst " + tag);
        // the calendar opens on the week of the next shift, because this week is empty
        await ExpectText(Test("calendar-event"), "Billedkunst " + tag);
        await ExpectText(Test("calendar-event"), "09:00 - 12:00");
        await ExpectText(Test("covered-count"), "1");
    }

    [Fact]
    public async Task Given_an_assigned_shift_when_the_school_writes_then_the_substitute_sees_the_message_and_can_answer()
    {
        var school = await Api.NewUser("EMPLOYER", "Besked Skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Besked Vikar");
        var tag = Guid.NewGuid().ToString("N")[..6];
        var shift = await Api.CreateShift(school, Day(14, 8), Day(14, 11), "Tysk " + tag);
        await Api.Approve(school, await Api.Apply(substitute, shift));

        // the school writes from the calendar
        await LogIn(school);
        await Test("calendar-event").ClickAsync();
        await Expect(Test("no-messages")).ToBeVisibleAsync();
        await ExpectText(Test("message-shift"), "Vikar: Besked Vikar");
        await Fill("[data-test=message-text]", "Klassen skal læse kapitel 3.");
        await Test("message-send").ClickAsync();
        await ExpectText(Test("message"), "Klassen skal læse kapitel 3.");
        await LogOut();

        // the substitute is notified, and the notification opens the conversation on the Beskeder page
        await LogIn(substitute);
        await Test("bell").ClickAsync();
        await Test("notification").Filter(new() { HasText = "Ny besked fra Besked Skole" }).ClickAsync();
        await ExpectText(Test("message"), "Klassen skal læse kapitel 3.");
        await Fill("[data-test=message-text]", "Det er modtaget.");
        await Test("message-send").ClickAsync();
        await ExpectText(Test("message").Nth(1), "Det er modtaget.");
        await Expect(Test("message").Nth(1)).ToHaveClassAsync(new System.Text.RegularExpressions.Regex("mine"));

        await Expect(Page).ToHaveURLAsync(new System.Text.RegularExpressions.Regex("/substitute/messages"));

        // the notification was read when the messages were opened, and the shift now has a blue dot
        await Menu("Dashboard");
        await Expect(Test("unread-count")).ToHaveCountAsync(0);
        await Expect(Test("message-dot")).ToBeVisibleAsync();
    }

    [Fact]
    public async Task Given_messages_when_the_user_opens_Beskeder_in_the_menu_then_the_conversations_are_listed_with_the_unread()
    {
        var school = await Api.NewUser("EMPLOYER", "Indbakke Skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Indbakke Vikar");
        var tag = Guid.NewGuid().ToString("N")[..6];
        var shift = await Api.CreateShift(school, Day(16, 8), Day(16, 12), "Musik " + tag);
        await Api.Approve(school, await Api.Apply(substitute, shift));
        await Api.SendMessage(school, shift, "Husk sangbøgerne.");

        // the substitute sees the number on Beskeder in the menu, and the conversation in the list
        await LogIn(substitute);
        await ExpectText(Test("menu-unread"), "1");
        await Menu("Beskeder");
        await ExpectText(Test("conversation"), "Indbakke Skole");
        await ExpectText(Test("conversation-last"), "Husk sangbøgerne.");
        // the newest conversation is opened, which reads it
        await ExpectText(Test("message"), "Husk sangbøgerne.");
        await Expect(Test("menu-unread")).ToHaveCountAsync(0);
        await Fill("[data-test=message-text]", "Jeg tager dem med.");
        await Test("message-send").ClickAsync();
        await ExpectText(Test("conversation-last"), "Dig: Jeg tager dem med.");
        await LogOut();

        // the school has Beskeder under Opret vagt and sees the answer
        await LogIn(school);
        await ExpectText(Test("menu-unread"), "1");
        await Menu("Beskeder");
        await ExpectText(Test("conversation"), "Indbakke Vikar");
        await ExpectText(Test("message").Nth(1), "Jeg tager dem med.");
    }

    [Fact]
    public async Task Given_a_covered_shift_when_the_school_clicks_it_on_the_dashboard_then_the_shift_opens_with_the_substitute_and_the_messages()
    {
        var school = await Api.NewUser("EMPLOYER", "Vagtside Skole");
        var substitute = await Api.NewUser("SUBSTITUTE", "Vagtside Vikar");
        var tag = Guid.NewGuid().ToString("N")[..6];
        var shift = await Api.CreateShift(school, Day(17, 9), Day(17, 12), "Historie " + tag);
        await Api.Approve(school, await Api.Apply(substitute, shift));

        await LogIn(school);
        await Test("upcoming-shift").ClickAsync();

        await Expect(Page).ToHaveURLAsync(WebUrl + $"/employer/shifts/{shift}");
        await ExpectText(Test("shift-status"), "Dækket");
        await ExpectText(Test("shift-covered-by"), "Vagtside Vikar");
        await Expect(Test("message-text")).ToBeVisibleAsync();

        // the substitute's dashboard opens the same shift, assigned to the substitute
        await LogOut();
        await LogIn(substitute);
        await Test("upcoming-shift").ClickAsync();
        await Expect(Page).ToHaveURLAsync(WebUrl + $"/substitute/shifts/{shift}");
        await ExpectText(Test("my-status"), "Tildelt dig");
        await Expect(Test("apply")).ToHaveCountAsync(0);
    }

    [Fact]
    public async Task Given_an_open_shift_when_the_school_clicks_it_in_the_calendar_then_it_says_that_messages_wait_for_an_assignment()
    {
        var school = await Api.NewUser("EMPLOYER", "Ledig Skole");
        var tag = Guid.NewGuid().ToString("N")[..6];
        await Api.CreateShift(school, Day(15, 10), Day(15, 13), "Engelsk " + tag);

        await LogIn(school);
        await ExpectText(Test("uncovered-count"), "1");
        await Test("calendar-event").ClickAsync();

        await ExpectText(Test("calendar-info"), "ikke dækket endnu");
        await Expect(Test("message-panel")).ToHaveCountAsync(0);
    }
}
