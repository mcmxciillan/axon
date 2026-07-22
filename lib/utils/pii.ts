export const PiiStripper = {
  strip(content: string): string {
    let stripped = content;

    // Emails
    stripped = stripped.replace(
      /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/g,
      "[REDACTED EMAIL]",
    );

    // Phones (simple format)
    stripped = stripped.replace(/\b\d{3}[-.]?\d{3}[-.]?\d{4}\b/g, "[REDACTED PHONE]");

    // URLs
    stripped = stripped.replace(/https?:\/\/[^\s]+/g, "[REDACTED URL]");

    // SSNs
    stripped = stripped.replace(/\b\d{3}-\d{2}-\d{4}\b/g, "[REDACTED SSN]");

    return stripped;
  },
};
