package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

// A message between the school and the substitute about an assigned shift (FR-19)
@Entity
@Table(name = "message")
public class Message {
    public static final int MAX_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id")
    private User sender;

    @Column(nullable = false)
    private String text;

    @Column(name = "sent_at", nullable = false)
    private OffsetDateTime sentAt;

    protected Message() {
        // for JPA
    }

    public Message(Shift shift, User sender, String text, OffsetDateTime sentAt) {
        this.shift = shift;
        this.sender = sender;
        this.text = text;
        this.sentAt = sentAt;
    }

    public Long getId() {
        return id;
    }

    public Shift getShift() {
        return shift;
    }

    public User getSender() {
        return sender;
    }

    public String getText() {
        return text;
    }

    public OffsetDateTime getSentAt() {
        return sentAt;
    }
}
