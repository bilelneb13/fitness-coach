package app.fitnesscoach.food.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Meal and recipe-page reading with the cheaper Claude model, as structured output. */
@Component
public class ClaudeFoodReader implements FoodReader {

    private static final Logger log = LoggerFactory.getLogger(ClaudeFoodReader.class);

    private final AiProperties props;
    private volatile AnthropicClient client;

    public ClaudeFoodReader(AiProperties props) {
        this.props = props;
    }

    @Override
    public boolean available() {
        return props.configured();
    }

    @Override
    public AiMeal meal(String systemPrompt, String text, byte[] image, String mediaType) {
        List<ContentBlockParam> content = new ArrayList<>();
        if (image != null) {
            content.add(ContentBlockParam.ofImage(Base64ImageSource.builder()
                    .data(Base64.getEncoder().encodeToString(image))
                    .mediaType(Base64ImageSource.MediaType.of(mediaType)).build()));
        }
        content.add(ContentBlockParam.ofText(text == null || text.isBlank() ? "Estimate the meal in the photo." : text));
        StructuredMessageCreateParams<AiMeal> params = MessageCreateParams.builder()
                .model(props.fastModel())
                .maxTokens(4000L)
                .system(systemPrompt)
                .outputConfig(AiMeal.class)
                .addUserMessageOfContentBlockParams(content)
                .build();
        return first(params);
    }

    @Override
    public AiRecipePage recipePage(String systemPrompt, String pageText) {
        StructuredMessageCreateParams<AiRecipePage> params = MessageCreateParams.builder()
                .model(props.fastModel())
                .maxTokens(8000L)
                .system(systemPrompt)
                .outputConfig(AiRecipePage.class)
                .addUserMessage(pageText)
                .build();
        return first(params);
    }

    private <T> T first(StructuredMessageCreateParams<T> params) {
        try {
            return client().messages().create(params).content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(typed -> typed.text())
                    .findFirst()
                    .orElseThrow(() -> new SuggestionsUnavailableException("The AI didn't answer. Try again."));
        } catch (AnthropicException e) {
            log.warn("Food reading failed: {}", e.getMessage());
            throw new SuggestionsUnavailableException("The AI service didn't answer. Try again in a minute.");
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
