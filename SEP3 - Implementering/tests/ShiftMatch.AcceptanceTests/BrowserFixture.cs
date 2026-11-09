using Microsoft.Playwright;
using ShiftMatch.TestSupport;

namespace ShiftMatch.AcceptanceTests;

// Starts one browser (the installed Microsoft Edge) for all acceptance tests
public class BrowserFixture : IAsyncLifetime
{
    public IPlaywright Playwright { get; private set; } = null!;
    public IBrowser Browser { get; private set; } = null!;

    public async Task InitializeAsync()
    {
        Playwright = await Microsoft.Playwright.Playwright.CreateAsync();
        Browser = await Playwright.Chromium.LaunchAsync(new BrowserTypeLaunchOptions
        {
            Channel = "msedge",
            Headless = Environment.GetEnvironmentVariable("SHIFTMATCH_HEADED") is null,
        });
    }

    public async Task DisposeAsync()
    {
        await Browser.CloseAsync();
        Playwright.Dispose();
    }
}

[CollectionDefinition("browser")]
public class BrowserCollection : ICollectionFixture<BrowserFixture>;

// Shared steps for the acceptance tests. "Given" is set up through the REST API (ApiDriver),
// "When" and "Then" happen in the user interface, as a user would do it.
[Collection("browser")]
public abstract class AcceptanceTest : IAsyncLifetime
{
    protected static readonly string WebUrl =
        (Environment.GetEnvironmentVariable("SHIFTMATCH_WEB_URL") ?? "http://localhost:5000").TrimEnd('/');

    protected readonly ApiDriver Api = new();
    private readonly BrowserFixture fixture;
    private IBrowserContext context = null!;
    protected IPage Page = null!;

    protected AcceptanceTest(BrowserFixture fixture)
    {
        this.fixture = fixture;
    }

    public async Task InitializeAsync()
    {
        context = await fixture.Browser.NewContextAsync(new BrowserNewContextOptions
        {
            ViewportSize = new ViewportSize { Width = 1400, Height = 900 },
            Locale = "da-DK",
        });
        context.SetDefaultTimeout(15000);
        Page = await context.NewPageAsync();
    }

    public async Task DisposeAsync() => await context.CloseAsync();

    protected async Task Open(string path)
    {
        await Page.GotoAsync(WebUrl + path);
    }

    protected async Task LogIn(TestUser user)
    {
        await Open("/login");
        await Page.FillAsync("#email", user.Email);
        await Page.FillAsync("#password", ApiDriver.Password);
        await Page.ClickAsync("button[type=submit]");
        await Page.WaitForSelectorAsync(".dashboard-page");
    }

    // Logs out and waits until the login page is shown, so the login is removed from the browser before the next step
    protected async Task LogOut()
    {
        await Page.ClickAsync("[data-test=logout]");
        await Page.WaitForURLAsync("**/login");
        await Page.WaitForSelectorAsync("#email");
    }

    // Opens a page from the sidebar menu, as the user would
    protected async Task Menu(string text)
    {
        await Page.ClickAsync($".sidebar nav >> text={text}");
        await Page.WaitForSelectorAsync("h1");
    }

    // Fills in a field and leaves it, so Blazor receives the change event
    protected async Task Fill(string selector, string value)
    {
        await Page.FillAsync(selector, value);
        await Page.PressAsync(selector, "Tab");
    }

    protected ILocator Test(string name) => Page.Locator($"[data-test={name}]");

    protected static async Task ExpectText(ILocator locator, string text) =>
        await Assertions.Expect(locator).ToContainTextAsync(text);

    protected static string DateValue(DateTimeOffset time) => time.ToString("yyyy-MM-dd");

    protected static string TimeValue(DateTimeOffset time) => time.ToString("HH:mm");
}
