package app.fitnesscoach.food.rules;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodNames;
import app.fitnesscoach.food.catalog.FoodTag;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Checks foods against people's hard rules and soft dislikes. Pure logic, no database. */
public final class RuleChecker {

    /** One person whose rules matter, with their name for messages. */
    public record Eater(UUID memberId, String name, Collection<FoodRule> rules, List<String> dislikes) {
    }

    public record Violation(UUID memberId, String memberName, FoodRule rule, String foodName, FoodTag tag) {
        public String message() {
            return "%s (%s) breaks %s's rule: %s".formatted(foodName, tag.name().toLowerCase(), memberName,
                    rule.label().toLowerCase());
        }
    }

    public record Dislike(UUID memberId, String memberName, String dislike, String foodName) {
    }

    private RuleChecker() {
    }

    public static List<Violation> violations(Collection<Food> foods, Collection<Eater> eaters) {
        List<Violation> out = new ArrayList<>();
        for (Eater e : eaters) {
            for (FoodRule rule : e.rules()) {
                for (Food f : foods) {
                    f.tags().stream().filter(rule.forbidden()::contains).findFirst()
                            .ifPresent(tag -> out.add(new Violation(e.memberId(), e.name(), rule, f.name(), tag)));
                }
            }
        }
        return out;
    }

    /** Dislikes match on words: a dislike of "mushroom" flags "Mushrooms". */
    public static List<Dislike> dislikes(Collection<Food> foods, Collection<Eater> eaters) {
        List<Dislike> out = new ArrayList<>();
        for (Eater e : eaters) {
            for (String d : e.dislikes()) {
                String wanted = FoodNames.normalize(d);
                if (wanted.isEmpty()) {
                    continue;
                }
                for (Food f : foods) {
                    boolean hit = (" " + FoodNames.normalize(f.name()) + " ").contains(" " + wanted + " ")
                            || f.aliases().stream().anyMatch(a -> FoodNames.normalize(a).equals(wanted));
                    if (hit) {
                        out.add(new Dislike(e.memberId(), e.name(), d, f.name()));
                    }
                }
            }
        }
        return out;
    }

    public static boolean allowed(Food food, Collection<FoodRule> rules) {
        return rules.stream().noneMatch(r -> food.tags().stream().anyMatch(r.forbidden()::contains));
    }
}
