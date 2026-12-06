using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json.Nodes;

namespace ShiftMatch.TestSupport;

// A logged-in test user
public record TestUser(long Id, string Name, string Email, string Role, string Token);

// The response from the logic server: status code and the JSON body
public record ApiResponse(HttpStatusCode Status, JsonNode? Body)
{
    public string? ErrorCode => Body?["code"]?.GetValue<string>();
}

// Calls the running logic server's REST API, so the tests can set up data and check results.
// The address is read from SHIFTMATCH_API_URL (default http://localhost:8081/).
public class ApiDriver
{
    public const string Password = "Test1234";
    private readonly HttpClient http;

    public ApiDriver()
    {
        var url = Environment.GetEnvironmentVariable("SHIFTMATCH_API_URL") ?? "http://localhost:8081/";
        http = new HttpClient { BaseAddress = new Uri(url.EndsWith('/') ? url : url + "/") };
    }

    // A time three weeks or more ahead, so the test shifts are always in the future
    public static DateTimeOffset Day(int daysAhead, int hour)
    {
        var date = DateTime.Today.AddDays(21 + daysAhead).AddHours(hour);
        return new DateTimeOffset(date, TimeZoneInfo.Local.GetUtcOffset(date));
    }

    public static string UniqueEmail(string prefix) => $"{prefix}-{Guid.NewGuid().ToString("N")[..8]}@test.dk";

    public async Task<TestUser> NewUser(string role, string name)
    {
        var email = UniqueEmail(role.ToLowerInvariant());
        var created = await Send(HttpMethod.Post, "api/accounts", null,
            new { name, email, password = Password, role });
        Expect(created, HttpStatusCode.Created);
        var login = await LogIn(email, Password);
        Expect(login, HttpStatusCode.OK);
        return new TestUser(created.Body!["id"]!.GetValue<long>(), name, email, role, login.Body!["token"]!.GetValue<string>());
    }

    public Task<ApiResponse> LogIn(string email, string password) =>
        Send(HttpMethod.Post, "api/login", null, new { email, password });

    public async Task<long> CreateShift(TestUser employer, DateTimeOffset start, DateTimeOffset end, string description,
        params string[] requiredCompetences)
    {
        var response = await Send(HttpMethod.Post, "api/shifts", employer.Token,
            new { start, end, description, requiredCompetences });
        Expect(response, HttpStatusCode.Created);
        return response.Body!["id"]!.GetValue<long>();
    }

    public async Task AddCompetence(TestUser substitute, string name) =>
        Expect(await Send(HttpMethod.Post, "api/profile/competences", substitute.Token, new { name }), HttpStatusCode.Created);

    public async Task AddAvailability(TestUser substitute, DateTimeOffset start, DateTimeOffset end) =>
        Expect(await Send(HttpMethod.Post, "api/profile/availability", substitute.Token, new { start, end }), HttpStatusCode.Created);

    public async Task<long> Apply(TestUser substitute, long shiftId)
    {
        var response = await Send(HttpMethod.Post, $"api/shifts/{shiftId}/applications", substitute.Token);
        Expect(response, HttpStatusCode.Created);
        return response.Body!["id"]!.GetValue<long>();
    }

    public async Task Approve(TestUser employer, long applicationId) =>
        Expect(await Send(HttpMethod.Post, $"api/applications/{applicationId}/approval", employer.Token), HttpStatusCode.OK);

    public async Task SendMessage(TestUser user, long shiftId, string text) =>
        Expect(await Send(HttpMethod.Post, $"api/shifts/{shiftId}/messages", user.Token, new { text }), HttpStatusCode.Created);

    public async Task<ApiResponse> Send(HttpMethod method, string path, string? token, object? body = null)
    {
        var request = new HttpRequestMessage(method, path);
        if (token is not null)
        {
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        }
        if (body is not null || method == HttpMethod.Post)
        {
            request.Content = JsonContent.Create(body ?? new { });
        }
        var response = await http.SendAsync(request);
        var text = await response.Content.ReadAsStringAsync();
        return new ApiResponse(response.StatusCode, string.IsNullOrWhiteSpace(text) ? null : JsonNode.Parse(text));
    }

    private static void Expect(ApiResponse response, HttpStatusCode status)
    {
        if (response.Status != status)
        {
            throw new InvalidOperationException($"Expected {status}, got {response.Status}: {response.Body}");
        }
    }
}
