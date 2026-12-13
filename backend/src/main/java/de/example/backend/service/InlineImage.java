package de.example.backend.service;

/**
 * An image that is embedded in a mail.
 */
public record InlineImage(byte[] data, String contentType) {
}
