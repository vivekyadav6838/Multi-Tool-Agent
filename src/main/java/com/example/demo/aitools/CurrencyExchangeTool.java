
package com.example.demo.aitools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CurrencyExchangeTool {

    private final RestClient restClient;

    public CurrencyExchangeTool(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("https://api.frankfurter.dev")
                .build();
    }

    @Tool(description = "Get the latest exchange rate between two currencies")
    public String exchangeCurrency(
            @ToolParam(description = "Source currency code, e.g. USD")
            String from,

            @ToolParam(description = "Target currency code, e.g. INR")
            String to) {

        System.out.println("Currency Exchange Tool called");

        return restClient.get()
                .uri("/v2/rate/{from}/{to}", from, to)
                .retrieve()
                .body(String.class);
    }
}
