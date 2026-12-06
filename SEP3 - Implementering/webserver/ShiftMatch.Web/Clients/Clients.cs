using ShiftMatch.Web.Models;
using ShiftMatch.Web.Services;

namespace ShiftMatch.Web.Clients;

// One client per controller in the logic server with one method per system operation (design document section 4.5)

public class AccountClient : ApiClient
{
    public AccountClient(HttpClient http, LoginState loginState) : base(http, loginState)
    {
    }

    public Task<User> CreateAccountAsync(CreateAccount createAccount) => Post<User>("api/accounts", createAccount);

    public Task<LoginResponse> LogInAsync(Login login) => Post<LoginResponse>("api/login", login);
}

public class ProfileClient : ApiClient
{
    public ProfileClient(HttpClient http, LoginState loginState) : base(http, loginState)
    {
    }

    public Task<Profile> GetProfileAsync() => Get<Profile>("api/profile");

    public Task<Competence> AddCompetenceAsync(Competence competence) => Post<Competence>("api/profile/competences", competence);

    public Task RemoveCompetenceAsync(long id) => Delete($"api/profile/competences/{id}");

    public Task<TimeRange> AddAvailabilityAsync(TimeRange timeRange) => Post<TimeRange>("api/profile/availability", timeRange);

    public Task RemoveAvailabilityAsync(long id) => Delete($"api/profile/availability/{id}");
}

public class ShiftClient : ApiClient
{
    public ShiftClient(HttpClient http, LoginState loginState) : base(http, loginState)
    {
    }

    public Task<Shift> CreateShiftAsync(CreateShift createShift) => Post<Shift>("api/shifts", createShift);

    public Task<List<OwnShift>> GetOwnShiftsAsync() => Get<List<OwnShift>>("api/shifts/own");

    public Task<List<Shift>> GetOpenShiftsAsync(bool suitableOnly) =>
        Get<List<Shift>>($"api/shifts/open?suitableOnly={suitableOnly.ToString().ToLowerInvariant()}");

    public Task<ShiftDetails> GetShiftDetailsAsync(long id) => Get<ShiftDetails>($"api/shifts/{id}");
}

public class ApplicationClient : ApiClient
{
    public ApplicationClient(HttpClient http, LoginState loginState) : base(http, loginState)
    {
    }

    public Task<Application> ApplyForShiftAsync(long id) => Post<Application>($"api/shifts/{id}/applications");

    public Task<OwnApplications> GetOwnApplicationsAsync() => Get<OwnApplications>("api/applications/own");

    public Task<ApplicantsResponse> GetApplicantsAsync(long id) => Get<ApplicantsResponse>($"api/shifts/{id}/applications");

    public Task<Assessment> GetAssessmentAsync(long id) => Get<Assessment>($"api/applications/{id}/assessment");

    public Task<Assignment> ApproveApplicationAsync(long id) => Post<Assignment>($"api/applications/{id}/approval");

    public Task<Application> RejectApplicationAsync(long id) => Post<Application>($"api/applications/{id}/rejection");
}

// Messages, notifications and the calendar are used by both roles (FR-19 to FR-21)
public class MessageClient : ApiClient
{
    public MessageClient(HttpClient http, LoginState loginState) : base(http, loginState)
    {
    }

    public Task<Conversation> GetMessagesAsync(long shiftId) => Get<Conversation>($"api/shifts/{shiftId}/messages");

    public Task<Message> SendMessageAsync(long shiftId, string text) =>
        Post<Message>($"api/shifts/{shiftId}/messages", new SendMessage(text));

    public Task<List<ConversationSummary>> GetConversationsAsync() => Get<List<ConversationSummary>>("api/conversations");

    public Task<NotificationsResponse> GetNotificationsAsync() => Get<NotificationsResponse>("api/notifications");

    public Task MarkNotificationsReadAsync() => Post<object?>("api/notifications/read");

    public Task<List<CalendarEntry>> GetCalendarAsync() => Get<List<CalendarEntry>>("api/calendar");
}
