using Microsoft.AspNetCore.Server.Kestrel.Core;
using ShiftMatch.Matching.Regler;
using ShiftMatch.Matching.Services;

var builder = WebApplication.CreateBuilder(args);

// gRPC kører over HTTP/2 uden TLS, så logikserveren kan forbinde med usePlaintext()
builder.WebHost.ConfigureKestrel(kestrel =>
    kestrel.ListenLocalhost(5001, listen => listen.Protocols = HttpProtocols.Http2));

builder.Services.AddGrpc();

// Reglerne registreres her. En ny type krav tilføjes som en ny IRegel (NFR-07).
builder.Services.AddSingleton<IRegel, Kompetenceregel>();
builder.Services.AddSingleton<IRegel, Tilgaengelighedsregel>();
builder.Services.AddSingleton<Matchingvurdering>();

var app = builder.Build();
app.MapGrpcService<MatchingServiceImpl>();
app.Run();
