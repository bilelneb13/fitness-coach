package app.fitnesscoach.food.shopping;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.food.shopping.ShoppingService.ExtraView;
import app.fitnesscoach.food.shopping.ShoppingService.ListView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The shared shopping list. Weeks run Monday to Sunday; any date picks its week. */
@RestController
@RequestMapping("/api/shopping")
public class ShoppingController {

    private final ShoppingService shopping;

    public ShoppingController(ShoppingService shopping) {
        this.shopping = shopping;
    }

    public record CheckRequest(@NotNull LocalDate week, @NotBlank @Size(max = 200) String key, boolean checked) {
    }

    public record ExtraRequest(@NotNull LocalDate week, @NotBlank @Size(max = 120) String label) {
    }

    public record ExtraCheckRequest(boolean checked) {
    }

    @GetMapping
    public ListView get(CurrentMember me, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week) {
        return shopping.get(me.id(), week);
    }

    @PutMapping("/checks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void check(CurrentMember me, @Valid @RequestBody CheckRequest body) {
        shopping.check(me.id(), body.week(), body.key(), body.checked());
    }

    @PostMapping("/extras")
    @ResponseStatus(HttpStatus.CREATED)
    public ExtraView addExtra(CurrentMember me, @Valid @RequestBody ExtraRequest body) {
        return shopping.addExtra(me.id(), body.week(), body.label());
    }

    @PutMapping("/extras/{id}")
    public ExtraView checkExtra(CurrentMember me, @PathVariable UUID id, @RequestBody ExtraCheckRequest body) {
        return shopping.setExtraChecked(me.id(), id, body.checked());
    }

    @DeleteMapping("/extras/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExtra(CurrentMember me, @PathVariable UUID id) {
        shopping.deleteExtra(me.id(), id);
    }
}
