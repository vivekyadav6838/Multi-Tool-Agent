package com.example.demo.service;

import com.example.demo.aitools.CalculatorTool;
import com.example.demo.aitools.CurrencyExchangeTool;
import com.openai.models.responses.ResponseInputItem;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class SummeriseService {
    private ChatClient chatClient;
    private final List<Message> history = Collections.synchronizedList(new ArrayList<>());
    private CalculatorTool calculatorTool;
    private CurrencyExchangeTool currencyExchangeTool;
    public SummeriseService(ChatClient.Builder builder,CalculatorTool calculatorTool ,CurrencyExchangeTool currencyExchangeTool)
    { this.calculatorTool=calculatorTool;
        this.chatClient= builder.build();
        this.currencyExchangeTool=currencyExchangeTool;
    }
    private final String SYSTEM_PROMPT="\n" +
            "ROLE:\n" +
            "You are a friendly and helpful AI assistant .\n" +
            "\n" +
            "TASK:\n" +
            "Follow these Rules\n" +
            "\n" +
            "Rule1:For Airthmatic Operation,Always use the Calculator Tool" +
            "Rule2: After reciving answer from calculator Tool ,expalin the answer in Natural human language"+
            "Rule3:For currency change related query you can use Currency exchnage Tool"+
            "\n" +
            "CONSTRAINTS:\n"

             ;

    public Flux<String> summerise(String message)
    {

        UserMessage userMsg = new UserMessage(message);
        List<Message> snapshot;
        synchronized (history) {
            history.add(userMsg);
            snapshot = new ArrayList<>(history);
        }

        StringBuilder fullResponse = new StringBuilder();
        Flux<String> output = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .messages(snapshot)
                .tools(calculatorTool,currencyExchangeTool)
                .stream()
                .content()
                .doOnNext(fullResponse::append)
                .doOnComplete(()->{
                    String text = fullResponse.toString();
                    if (!text.isEmpty()) {
                        history.add(new AssistantMessage(text));
                    }
                });


        return output;
    }

    public void clearHistory()
    {
        history.clear();
    }

}
