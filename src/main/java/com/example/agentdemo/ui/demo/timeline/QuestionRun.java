package com.example.agentdemo.ui.demo.timeline;

import com.example.agentdemo.harness.Agent;
import com.example.agentdemo.harness.ChatOptions;
import com.example.agentdemo.harness.ChatResponse;
import com.example.agentdemo.harness.Tool;
import com.example.agentdemo.ui.demo.settings.Pace;
import com.example.agentdemo.ui.demo.timeline.cards.DecisionCard;
import com.example.agentdemo.ui.demo.timeline.cards.ErrorCard;
import com.example.agentdemo.ui.demo.timeline.cards.FinalAnswerCard;
import com.example.agentdemo.ui.demo.timeline.cards.LoopCard;
import com.example.agentdemo.ui.demo.timeline.cards.LoopSummaryCard;
import com.example.agentdemo.ui.demo.timeline.cards.ObservationCard;
import com.example.agentdemo.ui.demo.timeline.cards.QuestionCard;
import com.example.agentdemo.ui.demo.timeline.cards.RequestCard;
import com.example.agentdemo.ui.demo.timeline.cards.StepStatsCard;
import com.example.agentdemo.ui.demo.timeline.cards.ToolCallCard;
import com.qxotic.jinfer.chat.Content;
import com.qxotic.jinfer.chat.Message;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

public class QuestionRun extends Composite<Div> implements Agent.Listener {

    private final UI ui;
    private final ModelInUse model;
    private final RequestHistory history;
    private final LoopStatistics statistics = new LoopStatistics();
    private final long questionStart = System.nanoTime();
    private final Pace pace;

    // Pacing runs on the agent's thread: each card stays alone for its reading time before the next
    // one appears, so a fast model doesn't show a whole loop step at once. The time spent waiting
    // is left out of every timing shown.
    private long lastReveal;
    private volatile long readingNanos; // of the card shown last, set on the UI thread
    private long pacingNanos;
    private boolean aStepIsShown;

    private LoopStepSection step;
    private RequestCard request;
    private List<Message> requestConversation = List.of();
    private int openStep;
    private long stepStart;
    private ChatResponse stepResponse;

    QuestionRun(UI ui, int number, String question, ModelInUse model, RequestHistory history, Pace pace) {
        this.ui = ui;
        this.model = model;
        this.history = history;
        this.pace = pace;
        getContent().addClassName("question-run");
        getContent().add(Timeline.heading("Question " + number));
        readingNanos = readingNanos(showInQuestion(new QuestionCard(question)));
        lastReveal = System.nanoTime();
    }

    @Override
    public void onRequest(int stepNumber, List<Message> conversation, List<Tool> tools, ChatOptions options) {
        if (aStepIsShown) {
            long closed = clock();
            reveal(() -> closeStep(closed));
        }
        aStepIsShown = true;
        long opened = clock();
        reveal(() -> openStep(stepNumber, opened, conversation, tools, options));
    }

    @Override
    public void onReasoning(String delta) {
        ui.access(() -> step.appendThinking(delta));
    }

    @Override
    public void onContent(String delta) {
        ui.access(() -> step.appendAnswer(delta));
    }

    @Override
    public void onResponse(int stepNumber, ChatResponse response) {
        ui.access(() -> {
            stepResponse = response;
            step.replyArrived();
            if (!step.streaming()) {
                step.appendThinking(response.reasoning());
                step.appendAnswer(response.content());
            }
            if (response.nativePrompt() != null) {
                request.showNativePrompt(response.nativePrompt(), history.previousNativePrompt());
                history.promptRead(response.nativePrompt());
            }
        });
        // The full reply (JSON and native output) is a step of its own, not part of the streamed text
        reveal(() -> {
            step.response().complete(response, requestConversation);
            return step.response();
        });
        reveal(() -> step.show(new DecisionCard(response.finishReason())));
    }

    @Override
    public void onToolCall(Content.ToolCall call, String result) {
        reveal(() -> {
            statistics.toolCalled(call.name());
            return step.show(new ToolCallCard(call, result));
        });
        reveal(() -> step.show(new ObservationCard()));
    }

    public void finish(String answer) {
        long now = clock();
        reveal(() -> closeStep(now));
        reveal(() -> showInQuestion(new FinalAnswerCard(answer)));
        reveal(() -> summarize(now));
    }

    public void fail(RuntimeException error) {
        long now = clock();
        ui.access(() -> {
            if (step != null) step.stopWaiting();
            closeStep(now);
        });
        reveal(() -> showInQuestion(new ErrorCard(error)));
        reveal(() -> summarize(now));
    }

    /**
     * Shows the next card, first waiting until the previous one has had its reading time. Waits for
     * the UI to add the card, so the next pause is measured from when it actually appeared.
     * {@code show} runs on the UI thread and returns the card it added, or null if it added none.
     */
    private void reveal(Supplier<LoopCard> show) {
        long start = System.nanoTime();
        long wait = lastReveal + readingNanos - start;
        if (wait > 0) {
            try {
                Thread.sleep(Duration.ofNanos(wait));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        Future<Void> shown = ui.access(() -> readingNanos = readingNanos(show.get()));
        try {
            shown.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            readingNanos = 0; // the UI failed or is gone; don't hold the agent back
        }
        lastReveal = System.nanoTime();
        pacingNanos += lastReveal - start;
    }

    private long readingNanos(LoopCard card) {
        return card == null ? 0 : (long) (card.readingTime().toNanos() * pace.factor());
    }

    /** Time as the agent experiences it: wall-clock time minus the pauses added for reading. */
    private long clock() {
        return System.nanoTime() - pacingNanos;
    }

    private LoopCard openStep(int stepNumber, long now, List<Message> conversation, List<Tool> tools, ChatOptions options) {
        openStep = stepNumber;
        stepStart = now;
        requestConversation = conversation;
        step = new LoopStepSection(stepNumber, options.stream());
        getContent().add(step);
        request = new RequestCard(stepNumber, conversation, tools, options, model, history);
        history.requestSent(conversation.size());
        step.show(request);
        step.waitForTheModel();
        return request;
    }

    private LoopCard closeStep(long now) {
        if (openStep == 0) return null;
        long stepNanos = now - stepStart;
        ChatResponse.Usage usage = stepResponse == null ? null : stepResponse.usage();
        String finishReason = stepResponse == null ? "–" : stepResponse.finishReason();
        StepStatsCard stats = step.show(new StepStatsCard(openStep, stepNanos, now - questionStart, usage));
        statistics.stepFinished(new LoopStatistics.Step(openStep, finishReason, usage, stepNanos));
        openStep = 0;
        stepResponse = null;
        return stats;
    }

    private LoopCard summarize(long now) {
        if (statistics.modelCalls() == 0) return null;
        return showInQuestion(new LoopSummaryCard(statistics, now - questionStart));
    }

    private LoopCard showInQuestion(LoopCard card) {
        getContent().add(card);
        return card;
    }
}
