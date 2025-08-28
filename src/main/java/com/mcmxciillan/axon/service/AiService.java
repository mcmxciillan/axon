package com.mcmxciillan.axon.service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Service
@ConditionalOnProperty(name = "app.ai.enabled", havingValue = "true", matchIfMissing = false)
public class AiService {
    private static final String ROLE_ASSISTANT = "assistant";
    private static final String BASE_SYSTEM_PROMPT = """
            You are a careful clinical writing assistant.
            - Do not create diagnoses; avoid hallucinations; state uncertainty.
            - Always de-identify content and avoid PII.
            - Structure outputs clearly and concisely.
            """;
    private final ChatModel chat;
    private final AiFileStore store;
    private final boolean enabled;

    public AiService(ChatModel chat,
            @Value("${app.ai.enabled:true}") boolean enabled) {
        this.chat = chat;
        this.store = new AiFileStore(Path.of("build", "storage", "ai"));
        this.enabled = enabled;
    }

    public record SessionInfo(String id, String clientName, java.time.Instant updatedAt, int messageCount) {
    }

    public record ChatResponse(String assistant) {
    }

    public AiFileStore.Session createSession(String username, String clientName) {
        requireEnabled();
        return store.create(username, sanitize(clientName));
    }

    public List<SessionInfo> listSessions(String username) {
        requireEnabled();
        List<SessionInfo> out = new ArrayList<>();
        for (AiFileStore.Session s : store.list(username)) {
            out.add(new SessionInfo(s.id(), s.clientName(), s.updatedAt(),
                    s.messages() == null ? 0 : s.messages().size()));
        }
        return out;
    }

    public AiFileStore.Session getSession(String username, String id) {
        requireEnabled();
        return store.read(username, id);
    }

    public AiFileStore.Session renameSession(String username, String id, String clientName) {
        requireEnabled();
        return store.rename(username, id, sanitize(clientName));
    }

    public boolean deleteSession(String username, String id) {
        requireEnabled();
        return store.delete(username, id);
    }

    public ChatResponse send(String username, String sessionId, String userContent, String noteType) {
        requireEnabled();
        AiFileStore.Session session = store.append(username, sessionId,
                new AiFileStore.Message("user", userContent, java.time.Instant.now()));

        // Build message list with context and last N turns
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(baseSystemPrompt()));
        if (session.context() != null && (notBlank(session.context().generalSummary()) ||
                (session.context().potentialSymptoms() != null && !session.context().potentialSymptoms().isEmpty()) ||
                (session.context().potentialNextSteps() != null
                        && !session.context().potentialNextSteps().isEmpty()))) {
            messages.add(new SystemMessage(renderContext(session.context())));
        }
        if (noteType != null && !noteType.isBlank()) {
            messages.add(new SystemMessage(notePrompt(noteType)));
        }
        List<AiFileStore.Message> hist = session.messages() == null ? List.of() : session.messages();
        int window = Math.min(hist.size(), 40); // take the last 40 messages
        for (int i = Math.max(0, hist.size() - window); i < hist.size(); i++) {
            AiFileStore.Message m = hist.get(i);
            if (Objects.equals(m.role(), ROLE_ASSISTANT))
                messages.add(new AssistantMessage(m.content()));
            else
                messages.add(new UserMessage(m.content()));
        }

        String reply = chat.call(new Prompt(messages)).getResult().getOutput().getText();
        store.append(username, sessionId, new AiFileStore.Message(ROLE_ASSISTANT, reply, java.time.Instant.now()));

        // If history too long, summarize then trim
        AiFileStore.Session after = store.read(username, sessionId);
        if (after.messages() != null && after.messages().size() > 200) {
            summarizeAndTrim(username, after);
        }
        return new ChatResponse(reply);
    }

    private void summarizeAndTrim(String username, AiFileStore.Session s) {
        List<Message> toSummarize = new ArrayList<>();
        toSummarize.add(new SystemMessage(
                "Summarize the following conversation between a clinician and an assistant. Provide: (1) general summary in 3-6 bullet points, (2) a tentative list of potential symptoms as bullet points, (3) potential next clinical steps as bullet points. Do not include PII. Keep concise."));
        List<AiFileStore.Message> hist = s.messages();
        int keepTail = 20; // keep last 20 messages intact
        int cutoff = Math.max(0, hist.size() - keepTail);
        for (int i = 0; i < cutoff; i++) {
            AiFileStore.Message m = hist.get(i);
            if (Objects.equals(m.role(), ROLE_ASSISTANT))
                toSummarize.add(new AssistantMessage(m.content()));
            else
                toSummarize.add(new UserMessage(m.content()));
        }
        String summary = chat.call(new Prompt(toSummarize)).getResult().getOutput().getText();
        // Parse bullets roughly into context sections
        var ctx = parseContext(summary);
        var trimmed = new ArrayList<AiFileStore.Message>(hist.subList(cutoff, hist.size()));
        var updated = new AiFileStore.Session(s.id(), s.clientName(), s.owner(), s.createdAt(), java.time.Instant.now(),
                ctx, trimmed);
        store.write(Path.of("build", "storage", "ai", AiFileStore.safe(username), AiFileStore.safe(s.id()) + ".json"),
                updated);
    }

    private static AiFileStore.Context parseContext(String summary) {
        List<String> general = new ArrayList<>();
        List<String> symptoms = new ArrayList<>();
        List<String> next = new ArrayList<>();
        // naive split by lines and headings
        for (String line : summary.split("\n")) {
            String l = line.trim();
            if (l.isEmpty())
                continue;
            String val = l.replaceFirst("^[-*•]\\s*", "").trim();
            if (l.toLowerCase().contains("symptom"))
                symptoms.add(val);
            else if (l.toLowerCase().contains("next"))
                next.add(val);
            else
                general.add(val);
        }
        return new AiFileStore.Context(String.join("\n", general), symptoms, next, java.time.Instant.now());
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String sanitize(String s) {
        return s == null ? "" : s.trim();
    }

    private String baseSystemPrompt() {
        return BASE_SYSTEM_PROMPT;
    }

    private String renderContext(AiFileStore.Context c) {
        StringBuilder sb = new StringBuilder();
        if (notBlank(c.generalSummary())) {
            sb.append("Context: General Summary\n").append(c.generalSummary()).append("\n\n");
        }
        if (c.potentialSymptoms() != null && !c.potentialSymptoms().isEmpty()) {
            sb.append("Context: Potential Symptoms\n");
            for (String s : c.potentialSymptoms())
                sb.append("- ").append(s).append("\n");
            sb.append("\n");
        }
        if (c.potentialNextSteps() != null && !c.potentialNextSteps().isEmpty()) {
            sb.append("Context: Potential Next Steps\n");
            for (String s : c.potentialNextSteps())
                sb.append("- ").append(s).append("\n");
            sb.append("\n");
        }
        return sb.toString();
    }

    private String notePrompt(String noteType) {
        String t = noteType.trim().toUpperCase();
        return switch (t) {
            case "SOAP" ->
                "Format the following notes as a SOAP note (Subjective, Objective, Assessment, Plan). Use clear section headers.";
            case "DAP" -> "Format the notes as a DAP note (Data, Assessment, Plan).";
            case "BIRP" -> "Format the notes as a BIRP note (Behavior, Intervention, Response, Plan).";
            case "GIRP" -> "Format the notes as a GIRP note.";
            case "PROGRESS" ->
                "Format as a concise clinical progress note with sections: Summary, Interventions, Client Response, Plan.";
            default -> "Format as a concise clinical progress note with clear sections.";
        };
    }

    private void requireEnabled() {
        if (!enabled)
            throw new IllegalStateException("AI feature disabled");
    }
}
