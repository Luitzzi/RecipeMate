package de.example.backend.entity.mail;

import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = MailEntity.tableName)
@Getter
@Setter
@NoArgsConstructor
public class MailEntity {
    public static final String tableName = "mails";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false)
    private String template;

    // JSON-serialized template variables, kept so a failed send could be retried from this row alone.
    @Column(columnDefinition = "text")
    private String variablesJson;

    @Column(nullable = false)
    private Locale locale;

    public enum MailStatus {
        PENDING,
        SENT,
        FAILED
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MailStatus status;

    @Column(columnDefinition = "text")
    @Nullable
    private String error;

    @Column(nullable = false)
    private Instant createdAt;

    @Nullable
    private Instant sentAt;

    public MailEntity(String recipient, String subject, String template, String variablesJson, Locale locale) {
        this.recipient = recipient;
        this.subject = subject;
        this.template = template;
        this.variablesJson = variablesJson;
        this.locale = locale;
        this.status = MailStatus.PENDING;
        this.createdAt = Instant.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true; // Ensures x.equals(x) == true
        if (!(o instanceof MailEntity that))
            return false;
        return getId() != null && Objects.equals(getId(), that.getId()); // Id is null if the entity was not persisted
                                                                         // yet. If so comparing it by id is not
                                                                         // possible.
    }

    @Override
    public int hashCode() {
        // Id is only assigned on persist -> Constant hashcode
        return MailEntity.class.hashCode();
    }
}
