package com.example.agentdemo.ui;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum LoopStage {
    QUESTION("①", "Question", """
            The user's message is appended to the conversation as a `user` message. \
            The conversation starts with a `system` prompt."""),
    REQUEST("②", "Request", """
            The agent sends the *whole* conversation plus a JSON Schema for every tool. \
            The model keeps no memory between calls, so every request repeats everything."""),
    THINKING("", "Thinking", """
            Optional, and not a step of the loop: thinking models reason first, before they respond, \
            and return that reasoning apart from the answer (`reasoning_content`). Show it, but \
            don't parse it, and don't send it back."""),
    RESPONSE("③", "Response", """
            The model's response comes back to the agent: `content` (a text answer), `tool_calls` \
            (tool names plus JSON arguments), or both, and a `finish_reason`. It is only structured \
            output; the agent decides what happens next."""),
    TOOL_CALL("④", "Tool calls", """
            The response ends with `finish_reason: "tool_calls"` and lists one or more calls, each \
            a tool name plus JSON arguments. The agent, not the model, runs each function."""),
    OBSERVATION("⑤", "Observation", """
            Each tool result (the *observation*) is appended as a `tool` message, linked to its call. \
            Then the next iteration of the loop starts at ②: the agent asks the model again, up to \
            the *Max iterations* limit."""),
    FINAL_ANSWER("⑥", "Final answer", """
            A response with `finish_reason: "stop"` has no tool calls; its `content` is the answer.""");

    private final String badge;
    private final String title;
    private final String explanationMarkdown;

    LoopStage(String badge, String title, String explanationMarkdown) {
        this.badge = badge;
        this.title = title;
        this.explanationMarkdown = explanationMarkdown;
    }

    /** The stage number (① … ⑥), or "" for Thinking, which is optional and not a step of its own. */
    public String badge() {
        return badge;
    }

    /** The title with its number in front, when it has one. */
    public String label() {
        return badge.isEmpty() ? title : badge + " " + title;
    }

    public String title() {
        return title;
    }

    public String explanationMarkdown() {
        return explanationMarkdown;
    }

    public String diagramKey() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<LoopStage> fromDiagramKey(String key) {
        return Arrays.stream(values()).filter(stage -> stage.diagramKey().equals(key)).findFirst();
    }
}
