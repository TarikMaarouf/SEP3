using ShiftMatch.Web.Clients;

namespace ShiftMatch.Web.Services;

// The number of unread messages, shown on "Beskeder" in the menu. One per user (scoped), so the Beskeder page
// can update the number in the menu as soon as a conversation is read.
public class UnreadMessages
{
    private readonly MessageClient messageClient;

    public UnreadMessages(MessageClient messageClient)
    {
        this.messageClient = messageClient;
    }

    public long Count { get; private set; }

    public event Action? Changed;

    public async Task RefreshAsync()
    {
        try
        {
            var conversations = await messageClient.GetConversationsAsync();
            Set(conversations.Sum(c => c.UnreadCount));
        }
        catch (ApiException)
        {
            // the number in the menu is only a help: the page itself shows the error
        }
    }

    public void Set(long count)
    {
        if (count != Count)
        {
            Count = count;
            Changed?.Invoke();
        }
    }
}
