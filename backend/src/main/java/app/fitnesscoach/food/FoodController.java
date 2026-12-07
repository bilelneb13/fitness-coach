package app.fitnesscoach.food;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.food.FoodProfileService.ProfileView;
import app.fitnesscoach.food.FoodProfileService.SettingsUpdate;
import app.fitnesscoach.food.FoodProfileService.Targets;
import app.fitnesscoach.food.catalog.CustomFood;
import app.fitnesscoach.food.catalog.CustomFoodRepository;
import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCategory;
import app.fitnesscoach.food.catalog.FoodLibrary;
import app.fitnesscoach.food.catalog.FoodTag;
import app.fitnesscoach.food.nutrition.ActivityLevel;
import app.fitnesscoach.food.rules.FoodRule;
import app.fitnesscoach.member.Member;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The food table, custom foods, and your own food settings and targets. */
@RestController
public class FoodController {

    private final FoodLibrary library;
    private final CustomFoodRepository customFoods;
    private final FoodMembers members;
    private final FoodProfileService profiles;

    public FoodController(FoodLibrary library, CustomFoodRepository customFoods, FoodMembers members,
                          FoodProfileService profiles) {
        this.library = library;
        this.customFoods = customFoods;
        this.members = members;
        this.profiles = profiles;
    }

    public record CustomFoodRequest(@NotBlank @Size(max = 80) String name, @NotNull FoodCategory category,
                                    @NotNull @DecimalMin("0") @DecimalMax("900") BigDecimal kcal,
                                    @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal protein,
                                    @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal carbs,
                                    @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal fat,
                                    Set<FoodTag> tags, @DecimalMin("0.1") @DecimalMax("5000") BigDecimal gramsPerPiece,
                                    @Size(max = 30) String pieceName) {
    }

    public record SettingsRequest(Set<FoodRule> rules, @Size(max = 30) List<@Size(max = 40) String> dislikes,
                                  ActivityLevel activityLevel,
                                  @DecimalMin("0") @DecimalMax("10") BigDecimal goalPacePct) {
    }

    public record TargetsRequest(@Min(1000) @Max(6000) Integer kcal, @Min(0) @Max(400) Integer protein,
                                 @Min(0) @Max(900) Integer carbs, @Min(0) @Max(300) Integer fat) {
    }

    /** Built-in and household foods; values per 100 g. */
    @GetMapping("/api/foods")
    @Transactional(readOnly = true)
    public List<Food> search(CurrentMember me, @RequestParam(required = false) String q) {
        Member m = members.get(me.id());
        return library.search(m.getHousehold().getId(), q, 25);
    }

    @PostMapping("/api/foods")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Food addCustom(CurrentMember me, @Valid @RequestBody CustomFoodRequest body) {
        Member m = members.get(me.id());
        BigDecimal macroKcal = body.protein().add(body.carbs()).multiply(BigDecimal.valueOf(4))
                .add(body.fat().multiply(BigDecimal.valueOf(9)));
        if (body.protein().add(body.carbs()).add(body.fat()).compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Protein, carbs and fat can't add up to more than 100 g per 100 g");
        }
        if (macroKcal.subtract(body.kcal()).abs().compareTo(BigDecimal.valueOf(120)) > 0) {
            throw new BadRequestException("Calories don't match the macros (4 kcal per g of protein and carbs, 9 per "
                    + "g of fat). Check the label: values must be per 100 g.");
        }
        CustomFood food = new CustomFood(m.getHousehold().getId(), body.name().trim(), body.category(), body.kcal(),
                body.protein(), body.carbs(), body.fat(), body.tags() == null ? Set.of() : body.tags(),
                body.gramsPerPiece(), body.gramsPerPiece() == null ? null
                : body.pieceName() == null || body.pieceName().isBlank() ? "piece" : body.pieceName().trim());
        customFoods.save(food);
        return food.toFood();
    }

    @GetMapping("/api/food/profile")
    public ProfileView profile(CurrentMember me) {
        return profiles.get(me.id());
    }

    @PutMapping("/api/food/profile")
    public ProfileView updateProfile(CurrentMember me, @Valid @RequestBody SettingsRequest body) {
        return profiles.updateSettings(me.id(), new SettingsUpdate(body.rules(), body.dislikes(),
                body.activityLevel(), body.goalPacePct()));
    }

    /** Type your own targets, or send an empty kcal to clear them. */
    @PutMapping("/api/food/targets")
    public ProfileView setTargets(CurrentMember me, @Valid @RequestBody TargetsRequest body) {
        return profiles.setTargets(me.id(), new Targets(body.kcal(), body.protein(), body.carbs(), body.fat()));
    }

    /** Save the calculated targets (one tap). */
    @PostMapping("/api/food/targets/accept-suggested")
    public ProfileView acceptSuggested(CurrentMember me) {
        return profiles.acceptSuggestion(me.id());
    }
}
