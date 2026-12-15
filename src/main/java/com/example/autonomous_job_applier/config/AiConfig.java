package com.example.autonomous_job_applier.config;


import com.example.autonomous_job_applier.tools.CandidateMemoryTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AiConfig {

    @Bean("matcherChatClient")
    public ChatClient matcherChatClient(ChatClient.Builder builder) {
        return builder
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    @Bean("browserAgentChatClient")
    public ChatClient browserAgentChatClient(
            ChatClient.Builder builder,
            SyncMcpToolCallbackProvider mcpTools,
            CandidateMemoryTools memoryTools) {
        return builder
                .defaultTools(mcpTools)
                .defaultTools(memoryTools)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    @Bean
    public RestClient restClient(RestClient.Builder builder) {
        return builder.build();
    }
}
