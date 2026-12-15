using System.Globalization;

namespace ShiftMatch.Web.Services;

// Shows dates, times and statuses in Danish, as in the design (e.g. "8. oktober · 08:00 - 16:00")
public static class Format
{
    // The assessment of an applicant. null means that the matching server did not respond (NFR-07).
    public static string Relevance(bool? relevant) => relevant switch
    {
        true => "Relevant",
        false => "Ikke relevant",
        null => "Ikke vurderet"
    };

    public static string RelevanceClass(bool? relevant) => relevant switch
    {
        true => "approved",
        false => "not-relevant",
        null => "waiting"
    };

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

    // Initials for the circles in the calendar and the messages, e.g. "Anna Andersen" -> "AA", "Strandskolen" -> "ST"
    public static string Initials(string name)
    {
        var words = name.Split(' ', StringSplitOptions.RemoveEmptyEntries);
        return words.Length switch
        {
            0 => "?",
            1 => words[0][..Math.Min(2, words[0].Length)].ToUpperInvariant(),
            _ => $"{char.ToUpperInvariant(words[0][0])}{char.ToUpperInvariant(words[^1][0])}",
        };
    }

    // How long ago, in Danish: "lige nu", "for 5 min. siden", "for 3 timer siden", "i går", or the date
    public static string Ago(DateTimeOffset time, DateTimeOffset now)
    {
        var age = now - time;
        if (age < TimeSpan.FromMinutes(1)) return "lige nu";
        if (age < TimeSpan.FromHours(1)) return $"for {(int)age.TotalMinutes} min. siden";
        if (age < TimeSpan.FromHours(24) && time.ToLocalTime().Date == now.ToLocalTime().Date)
        {
            var hours = (int)age.TotalHours;
            return hours == 1 ? "for 1 time siden" : $"for {hours} timer siden";
        }
        if (time.ToLocalTime().Date == now.ToLocalTime().Date.AddDays(-1)) return $"i går {time.ToLocalTime():HH:mm}";
        return Date(time);
    }

    // The greeting at the top of the dashboard
    public static string Greeting(DateTime now) => now.Hour switch
    {
        < 5 => "Godaften",
        < 10 => "Godmorgen",
        < 18 => "Goddag",
        _ => "Godaften",
    };

    // "Man" and "25. aug" for the date badge in the lists
    public static string ShortDay(DateTimeOffset time) => DayName(time.ToLocalTime().DateTime);

    // Man, Tir, Ons, Tor, Fre, Lør, Søn as in the calendar
    public static string DayName(DateTime day) => DayNames[((int)day.DayOfWeek + 6) % 7];

    private static readonly string[] DayNames = ["Man", "Tir", "Ons", "Tor", "Fre", "Lør", "Søn"];

    public static string ShortDate(DateTimeOffset time) => time.ToLocalTime().ToString("d. MMM", Danish).TrimEnd('.');
}
