using Microsoft.AspNetCore.Server.Kestrel.Core;
using ShiftMatch.Matching.Rules;
using ShiftMatch.Matching.Services;

var builder = WebApplication.CreateBuilder(args);

// gRPC runs over HTTP/2 without TLS, so the logic server can connect with usePlaintext()
builder.WebHost.ConfigureKestrel(kestrel =>
    kestrel.ListenLocalhost(5001, listen => listen.Protocols = HttpProtocols.Http2));

builder.Services.AddGrpc();

// The rules are registered here. A new type of requirement is added as a new IRule (NFR-07).
builder.Services.AddSingleton<IRule, CompetenceRule>();
builder.Services.AddSingleton<IRule, AvailabilityRule>();
builder.Services.AddSingleton<MatchingAssessor>();

var app = builder.Build();
app.MapGrpcService<MatchingServiceImpl>();
app.Run();

// Makes Program visible to the integration tests (WebApplicationFactory)
public partial class Program;
