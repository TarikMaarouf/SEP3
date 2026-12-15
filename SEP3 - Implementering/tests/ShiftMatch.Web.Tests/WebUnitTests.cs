using System.Net;
using System.Net.Http.Json;
using Microsoft.AspNetCore.Components.Server.ProtectedBrowserStorage;
using Microsoft.AspNetCore.DataProtection;
using Microsoft.JSInterop;
using ShiftMatch.Web.Clients;
using ShiftMatch.Web.Models;
using ShiftMatch.Web.Services;

namespace ShiftMatch.Web.Tests;

// Unit tests of the web server's clients and formatting. The logic server is replaced by a fake HTTP handler.
public class WebUnitTests
{
    // Returns a fixed response and remembers the request
    private class FakeHandler(HttpStatusCode status, object? body) : HttpMessageHandler
    {
        public HttpRequestMessage? Request { get; private set; }

        protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellationToken)
        {
            Request = request;
            var response = new HttpResponseMessage(status);
            if (body is not null)
            {
                response.Content = JsonContent.Create(body);
            }
            return Task.FromResult(response);
        }
    }

    private class NoJs : IJSRuntime
    {
        public ValueTask<TValue> InvokeAsync<TValue>(string identifier, object?[]? args) => default;
        public ValueTask<TValue> InvokeAsync<TValue>(string identifier, CancellationToken cancellationToken, object?[]? args) => default;
    }

    private static LoginState LoginState() =>
        new(new ProtectedSessionStorage(new NoJs(), new EphemeralDataProtectionProvider()));

    private static (ShiftClient Client, FakeHandler Handler) Client(HttpStatusCode status, object? body, LoginState? state = null)
    {
        var handler = new FakeHandler(status, body);
        var http = new HttpClient(handler) { BaseAddress = new Uri("http://logic/") };
        return (new ShiftClient(http, state ?? LoginState()), handler);
    }

    [Fact]
    public async Task NFR_06_an_error_response_becomes_an_ApiException_with_the_code_and_the_Danish_message()
    {
        var (client, _) = Client(HttpStatusCode.Conflict, new ErrorResponse("SHIFT_NOT_OPEN", "Vagten er ikke længere ledig."));
        var e = await Assert.ThrowsAsync<ApiException>(() => client.GetOwnShiftsAsync());
        Assert.Equal("SHIFT_NOT_OPEN", e.Code);
        Assert.Equal("Vagten er ikke længere ledig.", e.Message);
    }

    [Fact]
    public async Task NFR_07_applicants_without_an_assessment_are_read_and_shown_as_not_assessed()
    {
        var handler = new FakeHandler(HttpStatusCode.OK, new
        {
            assessed = false,
            noneRelevant = false,
            applicants = new[] { new { applicationId = 5, substitute = new { id = 2, name = "Anna" }, status = "PENDING", relevant = (bool?)null } }
        });
        var client = new ApplicationClient(new HttpClient(handler) { BaseAddress = new Uri("http://logic/") }, LoginState());

        var response = await client.GetApplicantsAsync(10);

        Assert.False(response.Assessed);
        Assert.Null(response.Applicants.Single().Relevant);
        Assert.Equal("Ikke vurderet", Format.Relevance(response.Applicants.Single().Relevant));
    }

    [Fact]
    public async Task DD1_the_token_is_sent_in_the_Authorization_header_after_login()
    {
        var state = LoginState();
        await state.LogIn(new LoginResponse("abc.def", new User(1, "Skole", "s@s.dk", "EMPLOYER")));
        var (client, handler) = Client(HttpStatusCode.OK, Array.Empty<OwnShift>(), state);

        await client.GetOwnShiftsAsync();

        Assert.Equal("Bearer", handler.Request!.Headers.Authorization!.Scheme);
        Assert.Equal("abc.def", handler.Request.Headers.Authorization.Parameter);
        Assert.Equal("/api/shifts/own", handler.Request.RequestUri!.AbsolutePath);
        Assert.Equal("/employer/dashboard", state.HomePage);
    }

    [Fact]
    public async Task FR_11_suitableOnly_is_sent_as_a_query_parameter()
    {
        var (client, handler) = Client(HttpStatusCode.OK, Array.Empty<Shift>());
        await client.GetOpenShiftsAsync(true);
        Assert.Equal("?suitableOnly=true", handler.Request!.RequestUri!.Query);
    }

    [Fact]
    public async Task A_logic_server_that_does_not_respond_gives_a_clear_message()
    {
        var http = new HttpClient(new ThrowingHandler()) { BaseAddress = new Uri("http://logic/") };
        var e = await Assert.ThrowsAsync<ApiException>(() => new ShiftClient(http, LoginState()).GetOwnShiftsAsync());
        Assert.Equal("LOGIC_SERVER_UNAVAILABLE", e.Code);
    }

    private class ThrowingHandler : HttpMessageHandler
    {
        protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellationToken) =>
            throw new HttpRequestException("connection refused");
    }

    [Theory]
    [InlineData("OPEN", "Ledig")]
    [InlineData("ASSIGNED", "Tildelt")]
    [InlineData("PENDING", "Afventer")]
    [InlineData("APPROVED", "Godkendt")]
    [InlineData("REJECTED", "Afvist")]
    public void The_English_statuses_are_shown_in_Danish(string status, string danish)
    {
        Assert.Equal(danish, Format.Status(status));
    }

    [Fact]
    public void A_shift_is_shown_with_date_and_time_as_in_the_design()
    {
        var start = new DateTimeOffset(2026, 10, 8, 8, 0, 0, TimeZoneInfo.Local.GetUtcOffset(new DateTime(2026, 10, 8)));
        Assert.Equal("8. oktober · 08:00 - 16:00", Format.DateAndTime(start, start.AddHours(8)));
    }

    // ---------- FR-19 to FR-21: messages, notifications and the calendar

    private static (MessageClient Client, FakeHandler Handler) Messages(HttpStatusCode status, object? body)
    {
        var handler = new FakeHandler(status, body);
        var http = new HttpClient(handler) { BaseAddress = new Uri("http://logic/") };
        return (new MessageClient(http, LoginState()), handler);
    }

    [Fact]
    public async Task FR_19_a_message_is_posted_to_the_shift_with_the_text_in_the_body()
    {
        var (client, handler) = Messages(HttpStatusCode.Created,
            new Message(1, "Strandskolen", "EMPLOYER", true, "Hej", DateTimeOffset.Now));

        await client.SendMessageAsync(42, "Hej");

        Assert.Equal(HttpMethod.Post, handler.Request!.Method);
        Assert.Equal("/api/shifts/42/messages", handler.Request.RequestUri!.AbsolutePath);
        Assert.Contains("\"text\":\"Hej\"", await handler.Request.Content!.ReadAsStringAsync());
    }

    [Fact]
    public async Task FR_20_the_notifications_are_read_from_the_contract_with_the_unread_count()
    {
        var (client, handler) = Messages(HttpStatusCode.OK, new
        {
            unreadCount = 1,
            notifications = new[] { new { id = 7, shiftId = 42, type = "MESSAGE", text = "Ny besked", createdAt = DateTimeOffset.Now, read = false } },
        });

        var result = await client.GetNotificationsAsync();

        Assert.Equal("/api/notifications", handler.Request!.RequestUri!.AbsolutePath);
        Assert.Equal(1, result.UnreadCount);
        Assert.Equal(42, result.Notifications[0].ShiftId);
        Assert.Equal("MESSAGE", result.Notifications[0].Type);
        Assert.False(result.Notifications[0].Read);
    }

    [Fact]
    public async Task FR_20_marking_as_read_accepts_an_empty_response()
    {
        var (client, handler) = Messages(HttpStatusCode.NoContent, null);
        await client.MarkNotificationsReadAsync();
        Assert.Equal("/api/notifications/read", handler.Request!.RequestUri!.AbsolutePath);
    }

    [Fact]
    public async Task FR_19_another_users_shift_gives_the_message_from_the_logic_server()
    {
        var (client, _) = Messages(HttpStatusCode.Conflict,
            new ErrorResponse("SHIFT_NOT_ASSIGNED", "Der kan først skrives beskeder, når vagten er tildelt en vikar."));
        var e = await Assert.ThrowsAsync<ApiException>(() => client.GetMessagesAsync(42));
        Assert.Equal("SHIFT_NOT_ASSIGNED", e.Code);
    }

    [Theory]
    [InlineData("Anna Andersen", "AA")]
    [InlineData("Strandskolen", "ST")]
    [InlineData("Skovbrynet Skole", "SS")]
    [InlineData("Bo", "BO")]
    public void The_calendar_shows_initials(string name, string initials)
    {
        Assert.Equal(initials, Format.Initials(name));
    }

    [Fact]
    public void The_time_of_a_message_is_shown_in_Danish()
    {
        var now = new DateTimeOffset(2026, 12, 6, 14, 0, 0, TimeZoneInfo.Local.GetUtcOffset(new DateTime(2026, 12, 6)));
        Assert.Equal("lige nu", Format.Ago(now.AddSeconds(-20), now));
        Assert.Equal("for 5 min. siden", Format.Ago(now.AddMinutes(-5), now));
        Assert.Equal("for 3 timer siden", Format.Ago(now.AddHours(-3), now));
        Assert.Equal("i går 20:00", Format.Ago(now.AddHours(-18), now));
        Assert.Equal("1. december", Format.Ago(now.AddDays(-5), now));
    }

    [Theory]
    [InlineData("2026-12-06", "2026-11-30")] // Sunday belongs to the week that started on Monday
    [InlineData("2026-12-07", "2026-12-07")]
    [InlineData("2026-12-10", "2026-12-07")]
    public void The_calendar_week_starts_on_Monday(string day, string monday)
    {
        Assert.Equal(DateTime.Parse(monday), ShiftMatch.Web.Components.Shared.WeekCalendar.Monday(DateTime.Parse(day)));
    }

    [Theory]
    [InlineData(7, "Godmorgen")]
    [InlineData(12, "Goddag")]
    [InlineData(20, "Godaften")]
    public void The_dashboard_greets_after_the_time_of_day(int hour, string greeting)
    {
        Assert.Equal(greeting, Format.Greeting(new DateTime(2026, 12, 7, hour, 0, 0)));
    }

    [Fact]
    public void The_date_badge_shows_short_Danish_day_and_date()
    {
        var monday = new DateTimeOffset(2026, 12, 7, 8, 0, 0, TimeZoneInfo.Local.GetUtcOffset(new DateTime(2026, 12, 7)));
        Assert.Equal("Man", Format.ShortDay(monday));
        Assert.Equal("Tor", Format.ShortDay(monday.AddDays(3)));
        Assert.Equal("7. dec", Format.ShortDate(monday));
    }

    [Fact]
    public async Task FR_19_the_conversations_are_read_with_null_when_nobody_has_written()
    {
        var (client, handler) = Messages(HttpStatusCode.OK, new[]
        {
            new { shiftId = 3, description = "Dansk", start = DateTimeOffset.Now, end = DateTimeOffset.Now.AddHours(2),
                  with = "Anna", withRole = "SUBSTITUTE", lastMessage = (string?)null, lastSentAt = (DateTimeOffset?)null,
                  lastMine = false, messageCount = 0, unreadCount = 0 },
        });

        var result = await client.GetConversationsAsync();

        Assert.Equal("/api/conversations", handler.Request!.RequestUri!.AbsolutePath);
        Assert.Equal("Anna", result[0].With);
        Assert.Null(result[0].LastMessage);
        Assert.Null(result[0].LastSentAt);
    }
}
