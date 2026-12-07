package app.fitnesscoach.food.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Recipe suggestions from the Claude API, as structured output that maps straight onto {@link AiRecipe}. */
@Component
public class ClaudeRecipeSuggester implements RecipeSuggester {

    private static final Logger log = LoggerFactory.getLogger(ClaudeRecipeSuggester.class);

    private final AiProperties props;
    private volatile AnthropicClient client;

    public ClaudeRecipeSuggester(AiProperties props) {
        this.props = props;
    }

    @Override
    public boolean available() {
        return props.configured();
    }

    @Override
    public List<AiRecipe> suggest(String systemPrompt, String userPrompt) {
        StructuredMessageCreateParams<AiRecipe.Batch> params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(16000L)
                .system(systemPrompt)
                .outputConfig(AiRecipe.Batch.class)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .addUserMessage(userPrompt)
                .build();
        List<AiRecipe> out = new ArrayList<>();
        try {
            client().messages().create(params).content().stream()
                    .flatMap(block -> block.text().stream())
                    .forEach(typed -> out.addAll(typed.text().recipes()));
        } catch (AnthropicServiceException e) {
            log.warn("Recipe suggestion failed: {}", e.getMessage());
            throw new SuggestionsUnavailableException("The AI service didn't answer. Try again in a minute.");
        }
        return out;
    }

    private AnthropicClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.builder().apiKey(props.apiKey()).timeout(Duration.ofSeconds(90))
                            .build();
                }
            }
        }
        return client;
    }
}
