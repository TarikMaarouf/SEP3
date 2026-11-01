using ShiftMatch.Web.Components;
using ShiftMatch.Web.Klienter;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddRazorComponents()
    .AddInteractiveServerComponents();

// Klienterne til logikserverens REST API
var logikserver = new Uri(builder.Configuration["Logikserver:Url"]!);
builder.Services.AddHttpClient<VagtKlient>(http => http.BaseAddress = logikserver);
builder.Services.AddHttpClient<AnsoegningKlient>(http => http.BaseAddress = logikserver);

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
