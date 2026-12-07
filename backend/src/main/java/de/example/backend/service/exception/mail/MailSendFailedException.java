package de.example.backend.service.exception.mail;

public class MailSendFailedException extends RuntimeException {
    public MailSendFailedException(Throwable cause) {
        super("Mail could not be sent.", cause);
    }
}
