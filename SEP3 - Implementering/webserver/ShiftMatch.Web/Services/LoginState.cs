using System.Security.Claims;
using Microsoft.AspNetCore.Components.Authorization;
using Microsoft.AspNetCore.Components.Server.ProtectedBrowserStorage;
using ShiftMatch.Web.Models;

namespace ShiftMatch.Web.Services;

// Remembers the token and the logged-in user (DD1), so the pages for the user's role can be shown.
// The token is also stored encrypted in the browser's session storage, so a reload does not log the user out.
// This only helps the user: access control is enforced by the logic server (NFR-02, NFR-04).
public class LoginState : AuthenticationStateProvider
{
    private const string StorageKey = "shiftmatch-login";
    private readonly ProtectedSessionStorage storage;
    private bool loaded;

    public LoginState(ProtectedSessionStorage storage)
    {
        this.storage = storage;
    }

    public string? Token { get; private set; }
    public User? User { get; private set; }
    public bool IsLoggedIn => Token is not null;
    public bool IsSubstitute => User?.Role == "SUBSTITUTE";
    public bool IsEmployer => User?.Role == "EMPLOYER";

    // The start page for the user's role
    public string HomePage => IsEmployer ? "/employer/dashboard" : "/substitute/dashboard";

    public async Task LoadAsync()
    {
        if (loaded)
        {
            return;
        }
        loaded = true;
        try
        {
            var stored = await storage.GetAsync<LoginResponse>(StorageKey);
            if (stored.Success && stored.Value is not null)
            {
                Token = stored.Value.Token;
                User = stored.Value.User;
            }
        }
        catch (Exception)
        {
            // the browser storage could not be read, e.g. after a key change: the user logs in again
        }
    }

    public async Task LogIn(LoginResponse response)
    {
        Token = response.Token;
        User = response.User;
        loaded = true;
        await storage.SetAsync(StorageKey, response);
        NotifyAuthenticationStateChanged(GetAuthenticationStateAsync());
    }

    public async Task LogOut()
    {
        Token = null;
        User = null;
        await storage.DeleteAsync(StorageKey);
        NotifyAuthenticationStateChanged(GetAuthenticationStateAsync());
    }

    public override Task<AuthenticationState> GetAuthenticationStateAsync()
    {
        var identity = User is null
            ? new ClaimsIdentity()
            : new ClaimsIdentity(new[]
            {
                new Claim(ClaimTypes.NameIdentifier, User.Id.ToString()),
                new Claim(ClaimTypes.Name, User.Name),
                new Claim(ClaimTypes.Role, User.Role),
            }, "ShiftMatch");
        return Task.FromResult(new AuthenticationState(new ClaimsPrincipal(identity)));
    }
}
