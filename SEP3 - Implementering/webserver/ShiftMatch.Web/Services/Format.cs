using System.Globalization;

namespace ShiftMatch.Web.Services;

// Shows dates, times and statuses in Danish, as in the design (e.g. "8. oktober · 08:00 - 16:00")
public static class Format
{
    private static readonly CultureInfo Danish = CultureInfo.GetCultureInfo("da-DK");

    public static string Date(DateTimeOffset time) => time.ToLocalTime().ToString("d. MMMM", Danish);

    public static string DateWithYear(DateTimeOffset time) => time.ToLocalTime().ToString("d. MMMM yyyy", Danish);

    public static string Time(DateTimeOffset start, DateTimeOffset end) =>
        $"{start.ToLocalTime():HH:mm} - {end.ToLocalTime():HH:mm}";

    public static string DateAndTime(DateTimeOffset start, DateTimeOffset end) =>
        start.ToLocalTime().Date == end.ToLocalTime().Date
            ? $"{Date(start)} · {Time(start, end)}"
            : $"{Date(start)} {start.ToLocalTime():HH:mm} - {Date(end)} {end.ToLocalTime():HH:mm}";

    // The status values in the contract are English. The user sees them in Danish.
    public static string Status(string status) => status switch
    {
        "OPEN" => "Ledig",
        "ASSIGNED" => "Tildelt",
        "PENDING" => "Afventer",
        "APPROVED" => "Godkendt",
        "REJECTED" => "Afvist",
        _ => status,
    };

    // CSS class for the status badge in the design
    public static string StatusClass(string status) => status switch
    {
        "PENDING" => "waiting",
        "APPROVED" or "ASSIGNED" => "approved",
        "REJECTED" => "rejected",
        "OPEN" => "open",
        _ => "",
    };
}
