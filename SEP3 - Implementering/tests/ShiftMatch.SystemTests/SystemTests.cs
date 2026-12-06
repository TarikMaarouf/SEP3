using System.Net;
using System.Text.Json.Nodes;
using ShiftMatch.TestSupport;
using static ShiftMatch.TestSupport.ApiDriver;

namespace ShiftMatch.SystemTests;

// System tests: the whole running system is tested from the outside through the REST API, i.e. the logic server
// (Java), the real matching server (C#, gRPC) and PostgreSQL together. Each test creates its own users,
// so the tests do not depend on the test data or on each other.
// Requires that the system is running (see README). The address is read from SHIFTMATCH_API_URL.
public class SystemTests
{
    private readonly ApiDriver api = new();

    [Fact]
    public async Task Whole_flow_with_the_real_matching_server()
    {
        var school = await api.NewUser("EMPLOYER", "Systemtestskolen");
        var anna = await api.NewUser("SUBSTITUTE", "Anna System");
        var bo = await api.NewUser("SUBSTITUTE", "Bo System");
        await api.AddCompetence(anna, "Dansk");
        await api.AddAvailability(anna, Day(0, 7), Day(0, 17));
        await api.AddAvailability(bo, Day(0, 7), Day(0, 17));
        var shift = await api.CreateShift(school, Day(0, 8), Day(0, 12), "Dansk i 4.b", " dansk ");

        // UC-6, FR-11: only Anna sees the shift as suitable (D1)
        Assert.Contains(shift, Ids(await api.Send(HttpMethod.Get, "api/shifts/open?suitableOnly=true", anna.Token)));
        Assert.DoesNotContain(shift, Ids(await api.Send(HttpMethod.Get, "api/shifts/open?suitableOnly=true", bo.Token)));

        // UC-6, FR-10: the details show which requirements Bo meets
        var details = await api.Send(HttpMethod.Get, $"api/shifts/{shift}", bo.Token);
        Assert.False(details.Body!["requirements"]![0]!["met"]!.GetValue<bool>());
        Assert.True(details.Body!["availableForWholeShift"]!.GetValue<bool>());

        var annasApplication = await api.Apply(anna, shift);
        var bosApplication = await api.Apply(bo, shift);

        // UC-9, FR-15: Anna is relevant and shown first, Bo is shown but not relevant (D6)
        var applicants = (await api.Send(HttpMethod.Get, $"api/shifts/{shift}/applications", school.Token)).Body!;
        Assert.False(applicants["noneRelevant"]!.GetValue<bool>());
        Assert.Equal("Anna System", applicants["applicants"]![0]!["substitute"]!["name"]!.GetValue<string>());
        Assert.True(applicants["applicants"]![0]!["relevant"]!.GetValue<bool>());
        Assert.False(applicants["applicants"]![1]!["relevant"]!.GetValue<bool>());

        // FR-16: the reason for Bo's assessment
        var assessment = (await api.Send(HttpMethod.Get, $"api/applications/{bosApplication}/assessment", school.Token)).Body!;
        Assert.Equal("dansk", assessment["requirements"]![0]!["competence"]!.GetValue<string>());
        Assert.False(assessment["requirements"]![0]!["met"]!.GetValue<bool>());

        // FR-17 and D6: the employer may approve Bo, even though he is not relevant
        var assignment = (await api.Send(HttpMethod.Post, $"api/applications/{bosApplication}/approval", school.Token)).Body!;
        Assert.Equal("ASSIGNED", assignment["shiftStatus"]!.GetValue<string>());
        Assert.Equal(1, assignment["rejectedCount"]!.GetValue<int>());

        // US-4.3: Anna sees the rejection, Bo sees the shift as upcoming
        var annasOwn = (await api.Send(HttpMethod.Get, "api/applications/own", anna.Token)).Body!;
        Assert.Equal("REJECTED", annasOwn["applications"]![0]!["status"]!.GetValue<string>());
        var bosOwn = (await api.Send(HttpMethod.Get, "api/applications/own", bo.Token)).Body!;
        Assert.Equal(shift, bosOwn["upcomingShifts"]![0]!["id"]!.GetValue<long>());

        // US-3.1 AK2: the assigned shift is no longer open, so it cannot be applied for
        Assert.DoesNotContain(shift, Ids(await api.Send(HttpMethod.Get, "api/shifts/open", anna.Token)));
        var late = await api.NewUser("SUBSTITUTE", "For sent");
        Assert.Equal("SHIFT_NOT_OPEN", (await api.Send(HttpMethod.Post, $"api/shifts/{shift}/applications", late.Token)).ErrorCode);
        Assert.Equal("APPLICATION_NOT_PENDING", (await api.Send(HttpMethod.Post, $"api/applications/{annasApplication}/approval", school.Token)).ErrorCode);
    }

    [Fact]
    public async Task DD3_availability_in_several_time_ranges_in_a_row_covers_the_shift()
    {
        var school = await api.NewUser("EMPLOYER", "Skole DD3");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar DD3");
        await api.AddAvailability(substitute, Day(1, 7), Day(1, 10));
        await api.AddAvailability(substitute, Day(1, 10), Day(1, 13));
        var covered = await api.CreateShift(school, Day(1, 8), Day(1, 12), "Dækket af to tidsrum");
        var gap = await api.CreateShift(school, Day(1, 12), Day(1, 15), "Rækker ud over tilgængeligheden");

        var suitable = Ids(await api.Send(HttpMethod.Get, "api/shifts/open?suitableOnly=true", substitute.Token));
        Assert.Contains(covered, suitable);
        Assert.DoesNotContain(gap, suitable);
    }

    [Fact]
    public async Task US_1_3_AK3_a_removed_competence_no_longer_counts_in_the_assessment()
    {
        var school = await api.NewUser("EMPLOYER", "Skole profil");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar profil");
        await api.AddCompetence(substitute, "matematik");
        await api.AddAvailability(substitute, Day(2, 7), Day(2, 17));
        var shift = await api.CreateShift(school, Day(2, 8), Day(2, 12), "Matematik", "matematik");
        var application = await api.Apply(substitute, shift);
        Assert.True(await Relevant(school, application));

        var competenceId = (await api.Send(HttpMethod.Get, "api/profile", substitute.Token)).Body!["competences"]![0]!["id"]!.GetValue<long>();
        Assert.Equal(HttpStatusCode.NoContent, (await api.Send(HttpMethod.Delete, $"api/profile/competences/{competenceId}", substitute.Token)).Status);

        Assert.False(await Relevant(school, application));
    }

    [Fact]
    public async Task US_1_4_AK3_a_removed_time_period_no_longer_counts_in_the_assessment()
    {
        var school = await api.NewUser("EMPLOYER", "Skole tidsrum");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar tidsrum");
        await api.AddAvailability(substitute, Day(2, 7), Day(2, 17));
        var shift = await api.CreateShift(school, Day(2, 8), Day(2, 12), "Uden krav");
        var application = await api.Apply(substitute, shift);
        Assert.True(await Relevant(school, application));

        var availabilityId = (await api.Send(HttpMethod.Get, "api/profile", substitute.Token)).Body!["availability"]![0]!["id"]!.GetValue<long>();
        Assert.Equal(HttpStatusCode.NoContent, (await api.Send(HttpMethod.Delete, $"api/profile/availability/{availabilityId}", substitute.Token)).Status);

        Assert.False(await Relevant(school, application));
    }

    [Fact]
    public async Task US_4_2_overlapping_shifts_are_rejected_and_back_to_back_shifts_are_accepted()
    {
        var school = await api.NewUser("EMPLOYER", "Skole overlap");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar overlap");
        var assigned = await api.CreateShift(school, Day(3, 8), Day(3, 12), "Tildelt");
        await api.Approve(school, await api.Apply(substitute, assigned));

        var overlapping = await api.CreateShift(school, Day(3, 11), Day(3, 14), "Overlapper");
        var backToBack = await api.CreateShift(school, Day(3, 12), Day(3, 15), "I forlængelse");

        Assert.Equal("OVERLAP", (await api.Send(HttpMethod.Post, $"api/shifts/{overlapping}/applications", substitute.Token)).ErrorCode);
        Assert.Equal(HttpStatusCode.Created, (await api.Send(HttpMethod.Post, $"api/shifts/{backToBack}/applications", substitute.Token)).Status);
    }

    [Fact]
    public async Task US_5_3_AK3_approval_is_rejected_if_the_applicant_has_meanwhile_got_an_overlapping_shift()
    {
        var schoolA = await api.NewUser("EMPLOYER", "Skole A");
        var schoolB = await api.NewUser("EMPLOYER", "Skole B");
        var substitute = await api.NewUser("SUBSTITUTE", "Travl vikar");
        var shiftA = await api.CreateShift(schoolA, Day(4, 8), Day(4, 12), "Vagt A");
        var shiftB = await api.CreateShift(schoolB, Day(4, 10), Day(4, 14), "Vagt B");
        var applicationA = await api.Apply(substitute, shiftA);
        var applicationB = await api.Apply(substitute, shiftB);

        await api.Approve(schoolA, applicationA);
        var second = await api.Send(HttpMethod.Post, $"api/applications/{applicationB}/approval", schoolB.Token);

        Assert.Equal("OVERLAP", second.ErrorCode);
        Assert.Equal("PENDING", (await api.Send(HttpMethod.Get, $"api/shifts/{shiftB}/applications", schoolB.Token))
            .Body!["applicants"]![0]!["status"]!.GetValue<string>());
    }

    [Fact]
    public async Task NFR_02_access_control_and_DD4_other_users_data()
    {
        var school = await api.NewUser("EMPLOYER", "Skole adgang");
        var otherSchool = await api.NewUser("EMPLOYER", "Anden skole");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar adgang");
        var shift = await api.CreateShift(school, Day(5, 8), Day(5, 12), "Kun min");

        Assert.Equal("NOT_LOGGED_IN", (await api.Send(HttpMethod.Get, "api/shifts/own", null)).ErrorCode);
        Assert.Equal("WRONG_ROLE", (await api.Send(HttpMethod.Get, "api/shifts/own", substitute.Token)).ErrorCode);
        Assert.Equal("WRONG_ROLE", (await api.Send(HttpMethod.Get, "api/profile", school.Token)).ErrorCode);
        Assert.Equal("NOT_FOUND", (await api.Send(HttpMethod.Get, $"api/shifts/{shift}/applications", otherSchool.Token)).ErrorCode);
        Assert.DoesNotContain(shift, Ids(await api.Send(HttpMethod.Get, "api/shifts/own", otherSchool.Token)));
    }

    [Fact]
    public async Task The_error_codes_from_the_contract_are_returned_with_a_message()
    {
        var school = await api.NewUser("EMPLOYER", "Skole fejl");
        var substitute = await api.NewUser("SUBSTITUTE", "Vikar fejl");
        await api.AddCompetence(substitute, "dansk");
        var shift = await api.CreateShift(school, Day(6, 8), Day(6, 12), "Fejl");
        await api.Apply(substitute, shift);

        var cases = new (string Code, Task<ApiResponse> Call)[]
        {
            ("MISSING_FIELD", api.Send(HttpMethod.Post, "api/accounts", null, new { name = "", email = UniqueEmail("x"), password = "x", role = "SUBSTITUTE" })),
            ("EMAIL_EXISTS", api.Send(HttpMethod.Post, "api/accounts", null, new { name = "X", email = substitute.Email.ToUpper(), password = "x", role = "SUBSTITUTE" })),
            ("INVALID_LOGIN", api.LogIn(substitute.Email, "forkert")),
            ("INVALID_LOGIN", api.LogIn(UniqueEmail("findes-ikke"), Password)),
            ("INVALID_TIME_RANGE", api.Send(HttpMethod.Post, "api/shifts", school.Token, new { start = Day(6, 12), end = Day(6, 8), description = "X" })),
            ("START_IN_PAST", api.Send(HttpMethod.Post, "api/shifts", school.Token, new { start = DateTimeOffset.Now.AddDays(-1), end = DateTimeOffset.Now.AddDays(-1).AddHours(2), description = "X" })),
            ("MISSING_FIELD", api.Send(HttpMethod.Post, "api/shifts", school.Token, new { start = Day(6, 8), end = Day(6, 12), description = " " })),
            ("COMPETENCE_EXISTS", api.Send(HttpMethod.Post, "api/profile/competences", substitute.Token, new { name = "DANSK" })),
            ("INVALID_TIME_RANGE", api.Send(HttpMethod.Post, "api/profile/availability", substitute.Token, new { start = Day(6, 12), end = Day(6, 8) })),
            ("ALREADY_APPLIED", api.Send(HttpMethod.Post, $"api/shifts/{shift}/applications", substitute.Token)),
            ("NOT_FOUND", api.Send(HttpMethod.Get, "api/shifts/999999999", substitute.Token)),
            ("NOT_FOUND", api.Send(HttpMethod.Delete, "api/profile/availability/999999999", substitute.Token)),
        };
        foreach (var (code, call) in cases)
        {
            var response = await call;
            Assert.Equal(code, response.ErrorCode);
            Assert.False(string.IsNullOrWhiteSpace(response.Body!["message"]!.GetValue<string>())); // NFR-06
        }
    }

    [Fact]
    public async Task FR_19_to_FR_21_after_a_match_both_are_notified_see_the_shift_in_the_calendar_and_can_write()
    {
        var school = await api.NewUser("EMPLOYER", "Beskedskolen");
        var anna = await api.NewUser("SUBSTITUTE", "Anna Besked");
        var bo = await api.NewUser("SUBSTITUTE", "Bo Besked");
        var shift = await api.CreateShift(school, Day(1, 8), Day(1, 12), "Natur/teknologi i 5.a");
        var annasApplication = await api.Apply(anna, shift);
        await api.Apply(bo, shift);

        // FR-20: the school is told about both applicants
        var schoolNotes = (await api.Send(HttpMethod.Get, "api/notifications", school.Token)).Body!;
        Assert.Equal(2, schoolNotes["unreadCount"]!.GetValue<long>());

        // FR-19: no messages before the shift is assigned
        Assert.Equal("SHIFT_NOT_ASSIGNED", (await api.Send(HttpMethod.Post, $"api/shifts/{shift}/messages", school.Token, new { text = "Hej" })).ErrorCode);

        await api.Approve(school, annasApplication);
        Assert.Contains("Det er et match!", FirstNotification(await api.Send(HttpMethod.Get, "api/notifications", anna.Token)));
        Assert.Contains("givet til en anden", FirstNotification(await api.Send(HttpMethod.Get, "api/notifications", bo.Token)));

        // FR-19: the school writes and Anna answers. Bo, who was rejected, cannot read the messages (DD4).
        await api.SendMessage(school, shift, "Klassen bygger vandraketter.");
        await api.SendMessage(anna, shift, "Fedt, jeg tager sodavand med.");
        var conversation = (await api.Send(HttpMethod.Get, $"api/shifts/{shift}/messages", anna.Token)).Body!;
        Assert.Equal(2, conversation["messages"]!.AsArray().Count);
        Assert.False(conversation["messages"]![0]!["mine"]!.GetValue<bool>());
        Assert.True(conversation["messages"]![1]!["mine"]!.GetValue<bool>());
        Assert.Equal("NOT_FOUND", (await api.Send(HttpMethod.Get, $"api/shifts/{shift}/messages", bo.Token)).ErrorCode);
        var tooLong = await api.Send(HttpMethod.Post, $"api/shifts/{shift}/messages", school.Token, new { text = new string('x', 1001) });
        Assert.Equal("MESSAGE_TOO_LONG", tooLong.ErrorCode);

        // FR-21: the calendar shows the shift as assigned to Anna with two messages, for both of them
        var schoolCalendar = (await api.Send(HttpMethod.Get, "api/calendar", school.Token)).Body!.AsArray();
        Assert.Equal("ASSIGNED", schoolCalendar[0]!["status"]!.GetValue<string>());
        Assert.Equal("Anna Besked", schoolCalendar[0]!["substitute"]!.GetValue<string>());
        Assert.Equal(2, schoolCalendar[0]!["messageCount"]!.GetValue<long>());
        var annasCalendar = (await api.Send(HttpMethod.Get, "api/calendar", anna.Token)).Body!.AsArray();
        Assert.Equal(shift, annasCalendar[0]!["shiftId"]!.GetValue<long>());
        Assert.Empty((await api.Send(HttpMethod.Get, "api/calendar", bo.Token)).Body!.AsArray());

        // FR-19: the list of conversations, with the last message and who wrote it
        var annasConversations = (await api.Send(HttpMethod.Get, "api/conversations", anna.Token)).Body!.AsArray();
        Assert.Equal("Beskedskolen", annasConversations[0]!["with"]!.GetValue<string>());
        Assert.Equal("Fedt, jeg tager sodavand med.", annasConversations[0]!["lastMessage"]!.GetValue<string>());
        Assert.True(annasConversations[0]!["lastMine"]!.GetValue<bool>());
        Assert.Empty((await api.Send(HttpMethod.Get, "api/conversations", bo.Token)).Body!.AsArray());
    }

    private static string FirstNotification(ApiResponse response) =>
        response.Body!["notifications"]![0]!["text"]!.GetValue<string>();

    private async Task<bool> Relevant(TestUser employer, long applicationId) =>
        (await api.Send(HttpMethod.Get, $"api/applications/{applicationId}/assessment", employer.Token)).Body!["relevant"]!.GetValue<bool>();

    private static List<long> Ids(ApiResponse response) =>
        response.Body!.AsArray().Select(s => s!["id"]!.GetValue<long>()).ToList();
}
