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
}
