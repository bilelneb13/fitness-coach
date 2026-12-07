package app.fitnesscoach.coach;

import app.fitnesscoach.food.ai.AiProperties;
import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import java.time.Duration;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** The weekly note from the Claude API: a few sentences of plain text around numbers Java already computed. */
@Component
public class ClaudeCoachWriter implements CoachWriter {

    private static final Logger log = LoggerFactory.getLogger(ClaudeCoachWriter.class);

    private final AiProperties props;
    private volatile AnthropicClient client;

    public ClaudeCoachWriter(AiProperties props) {
        this.props = props;
    }

    @Override
    public boolean available() {
        return props.configured();
    }

    @Override
    public String write(String systemPrompt, String userPrompt) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(2000L)
                .system(systemPrompt)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .addUserMessage(userPrompt)
                .build();
        try {
            String text = client().messages().create(params).content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(t -> t.text())
                    .collect(Collectors.joining("\n")).trim();
            return text.isEmpty() ? null : text;
        } catch (AnthropicException e) {
            log.warn("Weekly note failed: {}", e.getMessage());
            return null;
        }
    }

    private AnthropicClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.builder().apiKey(props.apiKey()).timeout(Duration.ofSeconds(60))
                            .build();
                }
            }
        }
        return client;
    }
}
