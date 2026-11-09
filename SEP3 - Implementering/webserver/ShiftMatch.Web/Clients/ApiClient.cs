using System.Net.Http.Headers;
using System.Net.Http.Json;
using ShiftMatch.Web.Models;
using ShiftMatch.Web.Services;

namespace ShiftMatch.Web.Clients;

// Shared base class for the clients for the logic server's REST API (design document section 4.5).
// It sends the token in the Authorization header (DD1) and turns an error response into an ApiException (NFR-06).
public abstract class ApiClient
{
    protected readonly HttpClient http;
    private readonly LoginState loginState;

    protected ApiClient(HttpClient http, LoginState loginState)
    {
        this.http = http;
        this.loginState = loginState;
    }

    protected Task<T> Get<T>(string path) => Send<T>(new HttpRequestMessage(HttpMethod.Get, path));

    protected Task<T> Post<T>(string path, object? body = null) =>
        Send<T>(new HttpRequestMessage(HttpMethod.Post, path) { Content = JsonContent.Create(body ?? new { }) });

    protected Task Delete(string path) => Send<object?>(new HttpRequestMessage(HttpMethod.Delete, path));

    protected async Task<T> Send<T>(HttpRequestMessage request)
    {
        if (loginState.Token is not null)
        {
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", loginState.Token);
        }
        HttpResponseMessage response;
        try
        {
            response = await http.SendAsync(request);
        }
        catch (HttpRequestException)
        {
            // the message is shown to the user and is therefore in Danish (NFR-06)
            throw new ApiException("LOGIC_SERVER_UNAVAILABLE", "Logikserveren svarer ikke. Prøv igen om lidt.");
        }
        if (!response.IsSuccessStatusCode)
        {
            // an error response has an Error object with a code and a message (design document section 3.6)
            ErrorResponse? error = null;
            try
            {
                error = await response.Content.ReadFromJsonAsync<ErrorResponse>();
            }
            catch (Exception)
            {
                // the body was not an Error object
            }
            throw new ApiException(error?.Code ?? "UNKNOWN", error?.Message ?? "Der opstod en fejl.");
        }
        if (response.Content.Headers.ContentLength == 0 || response.StatusCode == System.Net.HttpStatusCode.NoContent)
        {
            return default!;
        }
        return (await response.Content.ReadFromJsonAsync<T>())!;
    }
}

public class ApiException : Exception
{
    public string Code { get; }

    public ApiException(string code, string message) : base(message)
    {
        Code = code;
    }
}
