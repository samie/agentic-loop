package com.example.agentdemo.ui.demo.timeline;

import com.example.agentdemo.ui.demo.timeline.cards.LoopCard;
import com.example.agentdemo.ui.demo.timeline.cards.ResponseCard;
import com.example.agentdemo.ui.demo.timeline.cards.ThinkingCard;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.html.Div;

public class LoopStepSection extends Composite<Div> {

    private final boolean streaming;
    private final Div waiting = new Div();
    private ThinkingCard thinking;
    private ResponseCard response;

    LoopStepSection(int step, boolean streaming) {
        this.streaming = streaming;
        getContent().addClassName("loop-step");
        getContent().add(Timeline.heading("Iteration " + step));
        waiting.addClassName("waiting");
    }

    boolean streaming() {
        return streaming;
    }

    /** Adds a card at the end. The first card from the model takes the place of the waiting line. */
    <C extends LoopCard> C show(C card) {
        Div section = getContent();
        if (waiting.getParent().isPresent()) {
            section.replace(waiting, card);
        } else {
            section.add(card);
        }
        return card;
    }

    void waitForTheModel() {
        waiting.setText(streaming ? "⏳ The model is processing the prompt and generating its response…"
                : "⏳ The model is processing the prompt and generating its response. Streaming is off, "
                        + "so nothing appears until the response is complete…");
        getContent().add(waiting);
    }

    /** The reply is complete; the waiting line stays until the response card takes its place. */
    void replyArrived() {
        waiting.setText("✓ The model's response is complete.");
    }

    void stopWaiting() {
        waiting.removeFromParent();
    }

    void appendThinking(String delta) {
        if (thinking == null) {
            if (delta == null || delta.isBlank()) return;
            thinking = new ThinkingCard();
            show(thinking);
        }
        thinking.append(delta);
    }

    void appendAnswer(String delta) {
        if (response == null && (delta == null || delta.isBlank())) return;
        response().appendAnswer(delta);
    }

    ResponseCard response() {
        if (response == null) {
            response = new ResponseCard(streaming);
            show(response);
        }
        return response;
    }
}
