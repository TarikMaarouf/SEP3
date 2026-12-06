using Microsoft.AspNetCore.Components.Authorization;
using ShiftMatch.Web.Clients;
using ShiftMatch.Web.Components;
using ShiftMatch.Web.Services;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddRazorComponents()
    .AddInteractiveServerComponents();

// The login state lives as long as the user's connection (circuit) and is also used by Blazor's authentication
builder.Services.AddScoped<LoginState>();
builder.Services.AddScoped<AuthenticationStateProvider>(sp => sp.GetRequiredService<LoginState>());
builder.Services.AddCascadingAuthenticationState();

// The clients for the logic server's REST API (design document section 4.5)
var logicServer = new Uri(builder.Configuration["LogicServer:Url"]!);
builder.Services.AddHttpClient<AccountClient>(http => http.BaseAddress = logicServer);
builder.Services.AddHttpClient<ProfileClient>(http => http.BaseAddress = logicServer);
builder.Services.AddHttpClient<ShiftClient>(http => http.BaseAddress = logicServer);
builder.Services.AddHttpClient<ApplicationClient>(http => http.BaseAddress = logicServer);
builder.Services.AddHttpClient<MessageClient>(http => http.BaseAddress = logicServer);
builder.Services.AddScoped<UnreadMessages>();

var app = builder.Build();

if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Error", createScopeForErrors: true);
    app.UseHsts();
}
app.UseStatusCodePagesWithReExecute("/not-found", createScopeForStatusCodePages: true);

app.UseAntiforgery();

app.MapStaticAssets();
app.MapRazorComponents<App>()
    .AddInteractiveServerRenderMode();

app.Run();
