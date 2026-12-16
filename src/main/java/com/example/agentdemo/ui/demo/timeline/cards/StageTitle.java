package com.example.agentdemo.ui.demo.timeline.cards;

import com.example.agentdemo.ui.LoopStage;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;

/**
 * A card title that starts with the stage number (① … ⑥). The whole title opens a popover that
 * shows where this step is in the loop diagram.
 */
public class StageTitle extends Composite<Span> {

    private final LoopStage stage;
    private final Popover whereInTheLoop = new Popover();

    public StageTitle(LoopStage stage, String title) {
        this.stage = stage;
        Span heading = getContent();
        heading.addClassName("stage-title");
        if (!stage.badge().isEmpty()) { // Thinking has no number: it is optional, not a step
            Span number = new Span(stage.badge());
            number.addClassName("stage-number");
            number.getElement().setAttribute("aria-hidden", "true");
            heading.add(number);
        }
        heading.add(new Span(title));
        heading.getElement().setAttribute("tabindex", "0");
        heading.getElement().setAttribute("role", "button");
        heading.getElement().setAttribute("aria-label",
                (stage.badge() + " " + title).strip() + ": show where this step is in the loop");

        whereInTheLoop.setTarget(heading);
        whereInTheLoop.setOpenOnHover(true);
        whereInTheLoop.setOpenOnFocus(true);
        whereInTheLoop.setOpenOnClick(true);
        whereInTheLoop.setPosition(PopoverPosition.BOTTOM_START);
        whereInTheLoop.setWidth("640px");
        whereInTheLoop.setAriaLabel(stage.label() + " in the agentic loop");
        whereInTheLoop.addOpenedChangeListener(e -> {
            if (e.isOpened()) showTheOverviewOnFirstOpen();
        });
    }

    private void showTheOverviewOnFirstOpen() {
        if (whereInTheLoop.getChildren().findAny().isPresent()) return;
        whereInTheLoop.add(new StageOverview(stage, whereInTheLoop::close));
    }
}
