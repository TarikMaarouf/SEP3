namespace ShiftMatch.Web.Models;

// The data objects from design document section 3.5, which are sent as JSON to and from the logic server

public record CreateAccount(string Name, string Email, string Password, string Role);

public record Login(string Email, string Password);

public record User(long Id, string Name, string Email, string Role);

public record LoginResponse(string Token, User User);

public record Competence(long? Id, string Name);

public record TimeRange(long? Id, DateTimeOffset Start, DateTimeOffset End);

public record Profile(List<Competence> Competences, List<TimeRange> Availability);

public record CreateShift(DateTimeOffset Start, DateTimeOffset End, string Description, List<string> RequiredCompetences);

public record Shift(long Id, DateTimeOffset Start, DateTimeOffset End, string Description, string Status,
    string Employer, List<string> RequiredCompetences);

public record OwnShift(long Id, DateTimeOffset Start, DateTimeOffset End, string Description, string Status,
    string Employer, List<string> RequiredCompetences, int ApplicationCount);

public record Requirement(string Competence, bool Met);

public record ShiftDetails(long Id, DateTimeOffset Start, DateTimeOffset End, string Description, string Status,
    string Employer, List<string> RequiredCompetences, List<Requirement> Requirements, bool AvailableForWholeShift);

public record Application(long Id, string Status, Shift Shift);

public record OwnApplications(List<Application> Applications, List<Shift> UpcomingShifts);

public record SubstituteRef(long Id, string Name);

// Relevant is null when the matching server does not respond, so the applicant is not assessed (NFR-07)
public record Applicant(long ApplicationId, SubstituteRef Substitute, string Status, bool? Relevant);

// Applicants in the contract. The class is called ApplicantsResponse, because a property in C# cannot have the same name as its class.
public record ApplicantsResponse(bool Assessed, bool NoneRelevant, List<Applicant> Applicants)
{
    public const string NotAssessedMessage = "Vurderingen kan ikke foretages lige nu. Du kan stadig godkende eller afvise ansøgerne.";
}

public record Assessment(long ApplicationId, List<Requirement> Requirements, bool AvailableForWholeShift, bool Relevant);

public record Assignment(long ShiftId, string ShiftStatus, string ApplicationStatus, int RejectedCount);

// Error in the contract
public record ErrorResponse(string Code, string Message);

// Messages, notifications and the calendar (FR-19 to FR-21)

public record SendMessage(string Text);

public record Message(long Id, string Sender, string SenderRole, bool Mine, string Text, DateTimeOffset SentAt);

public record Conversation(long ShiftId, string Description, DateTimeOffset Start, DateTimeOffset End,
    string Employer, string Substitute, List<Message> Messages);

public record Notification(long Id, long ShiftId, string Type, string Text, DateTimeOffset CreatedAt, bool Read);

// One conversation in the list on the Beskeder page. LastMessage and LastSentAt are null when nobody has written yet.
public record ConversationSummary(long ShiftId, string Description, DateTimeOffset Start, DateTimeOffset End,
    string With, string WithRole, string? LastMessage, DateTimeOffset? LastSentAt, bool LastMine, int MessageCount, long UnreadCount);

// Notifications in the contract. Called NotificationsResponse for the same reason as ApplicantsResponse.
public record NotificationsResponse(long UnreadCount, List<Notification> Notifications);

// Status is ASSIGNED, OPEN or PENDING (the substitute's pending application). Substitute is null until the shift is assigned.
public record CalendarEntry(long ShiftId, DateTimeOffset Start, DateTimeOffset End, string Description, string Status,
    string Employer, string? Substitute, int ApplicationCount, long MessageCount);
