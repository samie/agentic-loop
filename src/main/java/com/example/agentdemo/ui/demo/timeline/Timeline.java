package com.example.agentdemo.ui.demo.timeline;

import com.example.agentdemo.ui.demo.settings.Pace;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.JavaScript;
import com.vaadin.flow.component.html.Div;

/**
 * The conversation, one {@link QuestionRun} per question. Scrolling is left to timeline-follow.js,
 * which keeps the newest card in view while the reader is at the bottom: Flow has no API for
 * "stick to the bottom unless the user scrolled away", and per-card scrollIntoView calls fight
 * each other while text streams in.
 */
@JavaScript("context://timeline-follow.js")
public class Timeline extends Composite<Div> {

    private final RequestHistory history = new RequestHistory();
    private int questions;

    public Timeline() {
        getContent().addClassName("timeline");
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        getElement().executeJs("window.timelineFollow(this)");
    }

    public QuestionRun startQuestion(String question, ModelInUse model, Pace pace) {
        QuestionRun run = new QuestionRun(UI.getCurrent(), ++questions, question, model, history, pace);
        getContent().add(run);
        getElement().executeJs("this.followPin()"); // asking a question means "show me what happens"
        return run;
    }

    public void systemPromptEdited() {
        history.systemPromptEdited();
    }

    public void clear() {
        getContent().removeAll();
        questions = 0;
        history.forget();
    }

    static Div heading(String text) {
        Div heading = new Div(text);
        heading.addClassName("timeline-heading");
        return heading;
    }
}
