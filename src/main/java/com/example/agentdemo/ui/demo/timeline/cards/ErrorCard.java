package com.example.agentdemo.ui.demo.timeline.cards;

import com.example.agentdemo.ui.LoopRole;

public class ErrorCard extends LoopCard {

    public ErrorCard(RuntimeException error) {
        super(LoopRole.ERROR, "The loop stopped", "");
        explain("Some errors can't be sent back to the model as a tool result, so the agent stops the loop.");
        addContent(dataBlock(String.valueOf(error.getMessage())));
    }
}
