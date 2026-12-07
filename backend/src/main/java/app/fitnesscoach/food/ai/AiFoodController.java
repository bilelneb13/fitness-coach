package app.fitnesscoach.food.ai;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.food.ai.MealEstimateService.EstimateView;
import app.fitnesscoach.food.ai.RecipeImportService.ImportView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Base64;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Meal estimates from words or a photo, and recipe import from a link. Nothing here saves anything. */
@RestController
public class AiFoodController {

    private final MealEstimateService estimates;
    private final RecipeImportService imports;

    public AiFoodController(MealEstimateService estimates, RecipeImportService imports) {
        this.estimates = estimates;
        this.imports = imports;
    }

    /** {@code image} is base64 (no data: prefix), up to about 5 MB. */
    public record EstimateRequest(@Size(max = 500) String text, @Size(max = 7_000_000) String image,
                                  String mediaType) {
    }

    public record ImportRequest(@NotBlank @Size(max = 2000) String url) {
    }

    @PostMapping("/api/food/estimate")
    public EstimateView estimate(CurrentMember me, @Valid @RequestBody EstimateRequest body) {
        byte[] image = null;
        if (body.image() != null && !body.image().isBlank()) {
            try {
                image = Base64.getDecoder().decode(body.image());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("The photo couldn't be read");
            }
        }
        return estimates.estimate(me.id(), body.text(), image, body.mediaType());
    }

    @PostMapping("/api/recipes/import")
    public ImportView importRecipe(CurrentMember me, @Valid @RequestBody ImportRequest body) {
        return imports.importUrl(me.id(), body.url());
    }

    @Configuration
    static class Fetching {
        @Bean
        RecipeImportService.PageFetcher pageFetcher() {
            return RecipeImportService.http();
        }
    }
}
