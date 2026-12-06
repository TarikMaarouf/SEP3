package dk.via.shiftmatch.entities;

// What a notification is about, so the web server can show the right icon and open the right page (FR-20)
public enum NotificationType {
    APPLIED,   // a substitute applied for the employer's shift
    APPROVED,  // the substitute got the shift: it is a match
    REJECTED,  // the substitute's application was rejected
    MESSAGE    // a new message on an assigned shift
}
