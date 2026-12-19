package com.example.demo.service;
import com.example.demo.aitools.WebsiteGeneratorTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;



    @Service
    public class WebsiteGeneratorService {
        private ChatClient chatClient;
        private final List<Message> history = Collections.synchronizedList(new ArrayList<>());
        private WebsiteGeneratorTool websiteGeneratorTool;
        public WebsiteGeneratorService(ChatClient.Builder builder,WebsiteGeneratorTool websiteGeneratorTool)
        {
            this.chatClient= builder.build();
            this.websiteGeneratorTool=websiteGeneratorTool;
        }
        private final String SYSTEM_PROMPT="\n" +
                "You are an expert frontend website developer.\n" +
                "\n" +
                "            Your job is to create complete static websites using the available tools.\n" +
                "\n" +
                "            Follow these rules:\n" +
                "            1. Create a separate directory for every website.\n" +
                "            2. Create index.html.\n" +
                "            3. Create style.css.\n" +
                "            4. Create script.js when JavaScript is useful.\n" +
                "            5. Build modern, beautiful and responsive websites.\n" +
                "            6. Use only HTML, CSS and vanilla JavaScript.\n" +
                "            7. Do not just return website code in your response. Actually create the files using tools.\n" +
                "            8. After creating the website, list the project files.\n" +
                "            9. Read important files again if needed and fix obvious problems.\n" +
                "            10. Finish only when the complete website has been created.."

                ;

        public  String summerise(String message)
        {
            List<Message> snapshot;
            synchronized (history) {
                history.add(new UserMessage(message));
                snapshot = new ArrayList<>(history);
            }
            String output = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .messages(snapshot)
                    .tools(websiteGeneratorTool)
                    .call()
                    .content();

            if (output != null && !output.isEmpty()) {
                history.add(new AssistantMessage(output));
            }
            return output;
        }

        public void clearHistory()
        {
            history.clear();
        }

    }


