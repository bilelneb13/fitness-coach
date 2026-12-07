package app.fitnesscoach.food.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads schema.org Recipe data (JSON-LD) from a page, and its visible text for the AI fallback. */
public final class RecipeHtml {

    private static final Pattern JSON_LD = Pattern.compile(
            "<script[^>]*type\\s*=\\s*[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    public record Found(String name, List<String> ingredients, List<String> steps, String servings) {
    }

    private RecipeHtml() {
    }

    public static Optional<Found> fromJsonLd(String html) {
        Matcher m = JSON_LD.matcher(html);
        while (m.find()) {
            try {
                JsonNode root = JSON.readTree(m.group(1).strip());
                Optional<JsonNode> recipe = findRecipe(root, 0);
                if (recipe.isPresent()) {
                    JsonNode r = recipe.get();
                    List<String> ingredients = new ArrayList<>();
                    JsonNode ing = r.has("recipeIngredient") ? r.get("recipeIngredient") : r.get("ingredients");
                    if (ing != null) {
                        if (ing.isArray()) {
                            ing.forEach(i -> ingredients.add(clean(i.asString())));
                        } else {
                            ingredients.add(clean(ing.asString()));
                        }
                    }
                    if (ingredients.isEmpty()) {
                        continue;
                    }
                    List<String> steps = new ArrayList<>();
                    collectSteps(r.get("recipeInstructions"), steps, 0);
                    String servings = null;
                    JsonNode y = r.get("recipeYield");
                    if (y != null) {
                        servings = clean(y.isArray() && !y.isEmpty() ? y.get(0).asString() : y.asString());
                    }
                    return Optional.of(new Found(clean(text(r.get("name"))), ingredients, steps, servings));
                }
            } catch (RuntimeException e) {
                // broken JSON-LD block: try the next one
            }
        }
        return Optional.empty();
    }

    private static Optional<JsonNode> findRecipe(JsonNode node, int depth) {
        if (node == null || depth > 6) {
            return Optional.empty();
        }
        if (node.isArray()) {
            for (JsonNode n : node) {
                Optional<JsonNode> r = findRecipe(n, depth + 1);
                if (r.isPresent()) {
                    return r;
                }
            }
            return Optional.empty();
        }
        if (!node.isObject()) {
            return Optional.empty();
        }
        JsonNode type = node.get("@type");
        if (type != null && (type.isArray() ? containsRecipe(type) : "Recipe".equalsIgnoreCase(type.asString()))) {
            return Optional.of(node);
        }
        for (String key : List.of("@graph", "mainEntity", "itemListElement")) {
            Optional<JsonNode> r = findRecipe(node.get(key), depth + 1);
            if (r.isPresent()) {
                return r;
            }
        }
        return Optional.empty();
    }

    private static boolean containsRecipe(JsonNode types) {
        for (JsonNode t : types) {
            if ("Recipe".equalsIgnoreCase(t.asString())) {
                return true;
            }
        }
        return false;
    }

    private static void collectSteps(JsonNode node, List<String> out, int depth) {
        if (node == null || depth > 4) {
            return;
        }
        if (node.isString()) {
            for (String line : clean(node.asString()).split("\\s*\\n\\s*")) {
                if (!line.isBlank()) {
                    out.add(line);
                }
            }
        } else if (node.isArray()) {
            node.forEach(n -> collectSteps(n, out, depth + 1));
        } else if (node.isObject()) {
            if (node.has("itemListElement")) {
                collectSteps(node.get("itemListElement"), out, depth + 1);
            } else if (node.has("text")) {
                out.add(clean(node.get("text").asString()));
            } else if (node.has("name")) {
                out.add(clean(node.get("name").asString()));
            }
        }
    }

    private static String text(JsonNode n) {
        return n == null ? null : n.isArray() && !n.isEmpty() ? n.get(0).asString() : n.asString();
    }

    /** Strips tags and decodes the common HTML entities. */
    static String clean(String s) {
        if (s == null) {
            return null;
        }
        return s.replaceAll("<[^>]+>", " ").replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&apos;", "'").replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&frac12;", "½").replace("&frac14;", "¼").replace("&frac34;", "¾")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ").strip();
    }

    /** The page's readable text, without scripts, styles and tags. */
    public static String visibleText(String html) {
        String s = html.replaceAll("(?is)<(script|style|noscript|svg|head)[^>]*>.*?</\\1>", " ")
                .replaceAll("(?i)<br\\s*/?>|</(p|li|h[1-6]|div|tr)>", "\n");
        return clean(s).replaceAll("\\n\\s*\\n+", "\n");
    }
}
