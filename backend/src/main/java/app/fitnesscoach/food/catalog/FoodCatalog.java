package app.fitnesscoach.food.catalog;

import static app.fitnesscoach.food.catalog.FoodCategory.*;
import static app.fitnesscoach.food.catalog.FoodTag.*;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The built-in food table: values per 100 g from the open CIQUAL (ANSES) and USDA FoodData Central tables,
 * rounded. It lives in code so it is reviewed like code; ids are stable because recipes point at them.
 * Anything missing can be added per household as a custom food (values from the package label).
 */
public final class FoodCatalog {

    private static final Map<String, Food> BY_ID = new LinkedHashMap<>();

    static {
        add("chicken-breast", "Chicken breast", MEAT_FISH, "120", "22.5", "0", "2.6", Set.of(MEAT), null, null, null, "chicken", "chicken fillet", "chicken breasts", "blanc de poulet", "poulet");
        add("chicken-thigh", "Chicken thigh, skinless", MEAT_FISH, "121", "19.7", "0", "4.1", Set.of(MEAT), null, null, null, "chicken thighs", "boneless chicken thigh", "cuisse de poulet");
        add("turkey-breast", "Turkey breast", MEAT_FISH, "114", "23.7", "0", "1.5", Set.of(MEAT), null, null, null, "turkey", "dinde", "escalope de dinde");
        add("beef-mince-5", "Lean beef mince (5% fat)", MEAT_FISH, "137", "21.4", "0", "5", Set.of(MEAT), null, null, null, "lean ground beef", "beef mince", "ground beef", "steak hache 5", "boeuf hache");
        add("beef-mince-15", "Beef mince, 15% fat", MEAT_FISH, "215", "18.6", "0", "15", Set.of(MEAT), null, null, null, "ground beef 15", "steak hache 15");
        add("beef-steak", "Beef steak, lean", MEAT_FISH, "150", "22", "0", "6.5", Set.of(MEAT), null, null, null, "steak", "sirloin", "rump steak", "beef");
        add("lamb", "Lamb, lean", MEAT_FISH, "162", "20", "0", "9", Set.of(MEAT), null, null, null, "lamb leg", "agneau");
        add("pork-loin", "Pork loin", MEAT_FISH, "143", "21", "0", "6.5", Set.of(MEAT, PORK), null, null, null, "pork", "pork chop", "porc");
        add("bacon", "Bacon", MEAT_FISH, "417", "13", "1.4", "40", Set.of(MEAT, PORK), null, null, null, "lardons", "streaky bacon");
        add("ham", "Cooked ham", MEAT_FISH, "107", "18", "1.5", "3.5", Set.of(MEAT, PORK), "30", "slice", null, "ham", "jambon");
        add("halal-sausage", "Beef or chicken sausage", MEAT_FISH, "230", "15", "3", "18", Set.of(MEAT), "60", "sausage", null, "sausage", "merguez", "sausages");
        add("salmon", "Salmon", MEAT_FISH, "208", "20", "0", "13", Set.of(FISH), null, null, null, "salmon fillet", "saumon");
        add("cod", "Cod or white fish", MEAT_FISH, "82", "18", "0", "0.7", Set.of(FISH), null, null, null, "cod", "white fish", "cabillaud", "hake", "colin");
        add("tuna-canned", "Tuna, canned in water (drained)", MEAT_FISH, "116", "26", "0", "1", Set.of(FISH), "112", "can", null, "tuna", "canned tuna", "thon");
        add("shrimp", "Shrimp", MEAT_FISH, "85", "20", "0", "0.5", Set.of(SHELLFISH), null, null, null, "prawns", "shrimps", "crevettes");
        add("egg", "Egg", DAIRY_EGGS, "143", "12.6", "0.7", "9.5", Set.of(EGGS), "55", "egg", null, "eggs", "whole egg", "oeuf", "oeufs");
        add("egg-white", "Egg white", DAIRY_EGGS, "52", "10.9", "0.7", "0.2", Set.of(EGGS), null, null, "1.03", "egg whites", "blanc d oeuf");
        add("milk-semi", "Semi-skimmed milk", DAIRY_EGGS, "47", "3.4", "4.8", "1.6", Set.of(LACTOSE), null, null, "1.03", "milk", "lait", "lait demi ecreme");
        add("milk-whole", "Whole milk", DAIRY_EGGS, "64", "3.3", "4.8", "3.6", Set.of(LACTOSE), null, null, "1.03", "full fat milk", "lait entier");
        add("greek-yogurt-0", "Greek yogurt, 0% fat", DAIRY_EGGS, "59", "10.3", "3.6", "0.4", Set.of(LACTOSE), null, null, null, "greek yogurt", "greek yoghurt", "yogurt", "yoghurt");
        add("skyr", "Skyr", DAIRY_EGGS, "63", "11", "4", "0.2", Set.of(LACTOSE), null, null, null);
        add("fromage-blanc-0", "Fromage blanc, 0%", DAIRY_EGGS, "46", "7.5", "4", "0.2", Set.of(LACTOSE), null, null, null, "fromage blanc", "quark");
        add("cottage-cheese", "Cottage cheese", DAIRY_EGGS, "98", "11", "3.4", "4.3", Set.of(LACTOSE), null, null, null);
        add("mozzarella", "Mozzarella", DAIRY_EGGS, "250", "18", "2", "19", Set.of(LACTOSE), "125", "ball", null, "mozzarella ball");
        add("cheddar", "Hard cheese (cheddar, emmental)", DAIRY_EGGS, "403", "25", "1.3", "33", Set.of(LACTOSE), null, null, null, "cheddar", "emmental", "gruyere", "grated cheese", "cheese");
        add("parmesan", "Parmesan", DAIRY_EGGS, "392", "36", "3", "26", Set.of(LACTOSE), null, null, null, "parmigiano", "grana padano");
        add("feta", "Feta", DAIRY_EGGS, "264", "14", "4", "21", Set.of(LACTOSE), null, null, null);
        add("butter", "Butter", DAIRY_EGGS, "717", "0.9", "0.1", "81", Set.of(LACTOSE), null, null, "0.91", "beurre");
        add("creme-fraiche", "Crème fraîche (30%)", DAIRY_EGGS, "292", "2.4", "3", "30", Set.of(LACTOSE), null, null, "1", "creme fraiche", "sour cream", "heavy cream", "double cream");
        add("cooking-cream-light", "Light cooking cream (15%)", DAIRY_EGGS, "160", "3", "4", "15", Set.of(LACTOSE), null, null, "1", "light cream", "cream", "creme legere", "cooking cream");
        add("whey-protein", "Whey protein", SUPPLEMENTS, "400", "78", "8", "6", Set.of(LACTOSE), "30", "scoop", null, "whey", "protein powder", "whey isolate", "protein shake");
        add("rice-white", "White rice (dry)", GRAINS_BREAD, "360", "7", "79", "0.6", Set.of(), null, null, null, "rice", "white rice", "riz");
        add("rice-basmati", "Basmati rice (dry)", GRAINS_BREAD, "356", "8", "78", "0.9", Set.of(), null, null, null, "basmati", "basmati rice");
        add("rice-brown", "Brown rice (dry)", GRAINS_BREAD, "362", "7.5", "76", "2.7", Set.of(), null, null, null, "brown rice", "riz complet");
        add("rice-cooked", "Rice, cooked", GRAINS_BREAD, "130", "2.7", "28", "0.3", Set.of(), null, null, null, "cooked rice");
        add("pasta", "Pasta (dry)", GRAINS_BREAD, "358", "12.5", "72", "1.5", Set.of(GLUTEN), null, null, null, "spaghetti", "penne", "fusilli", "macaroni", "tagliatelle", "pates");
        add("pasta-wholewheat", "Wholewheat pasta (dry)", GRAINS_BREAD, "348", "13.5", "64", "2.5", Set.of(GLUTEN), null, null, null, "whole wheat pasta", "pates completes");
        add("pasta-cooked", "Pasta, cooked", GRAINS_BREAD, "158", "5.8", "31", "0.9", Set.of(GLUTEN), null, null, null, "cooked pasta");
        add("couscous", "Couscous (dry)", GRAINS_BREAD, "376", "12.8", "77", "0.6", Set.of(GLUTEN), null, null, null, "semoule");
        add("bulgur", "Bulgur (dry)", GRAINS_BREAD, "342", "12", "76", "1.3", Set.of(GLUTEN), null, null, null, "boulgour");
        add("quinoa", "Quinoa (dry)", GRAINS_BREAD, "368", "14", "64", "6", Set.of(), null, null, null);
        add("oats", "Oats", GRAINS_BREAD, "379", "13", "67", "6.5", Set.of(GLUTEN), null, null, null, "oatmeal", "rolled oats", "porridge oats", "flocons d avoine");
        add("bread-wholemeal", "Wholemeal bread", GRAINS_BREAD, "247", "13", "41", "3.4", Set.of(GLUTEN), "35", "slice", null, "wholemeal bread", "whole wheat bread", "brown bread", "pain complet", "bread");
        add("baguette", "Baguette or white bread", GRAINS_BREAD, "270", "9", "55", "1.5", Set.of(GLUTEN), null, null, null, "white bread", "pain");
        add("tortilla-wrap", "Tortilla wrap", GRAINS_BREAD, "310", "8.5", "52", "7.5", Set.of(GLUTEN), "60", "wrap", null, "tortilla", "wraps", "tortillas");
        add("flour", "Wheat flour", PANTRY, "364", "10", "76", "1", Set.of(GLUTEN), null, null, null, "farine", "plain flour");
        add("rice-noodles", "Rice noodles (dry)", GRAINS_BREAD, "364", "6", "80", "0.6", Set.of(), null, null, null, "vermicelli");
        add("potato", "Potato", PRODUCE, "77", "2", "17", "0.1", Set.of(), "170", "potato", null, "potatoes", "pomme de terre", "pommes de terre");
        add("sweet-potato", "Sweet potato", PRODUCE, "86", "1.6", "20", "0.1", Set.of(), "200", "sweet potato", null, "sweet potatoes", "patate douce");
        add("lentils", "Lentils (dry)", LEGUMES, "352", "24.6", "63", "1.1", Set.of(), null, null, null, "lentils", "red lentils", "green lentils", "lentilles");
        add("chickpeas-canned", "Chickpeas, canned (drained)", LEGUMES, "130", "7", "18", "2.5", Set.of(), "240", "can", null, "chickpeas", "pois chiches");
        add("kidney-beans-canned", "Kidney beans, canned (drained)", LEGUMES, "100", "7", "14", "0.5", Set.of(), "240", "can", null, "kidney beans", "red beans", "haricots rouges", "beans");
        add("tofu", "Tofu, firm", LEGUMES, "144", "15.6", "3", "8.7", Set.of(), null, null, null);
        add("onion", "Onion", PRODUCE, "40", "1.1", "9.3", "0.1", Set.of(), "110", "onion", null, "onions", "oignon", "red onion");
        add("garlic", "Garlic", PRODUCE, "149", "6.4", "33", "0.5", Set.of(), "5", "clove", null, "garlic clove", "garlic cloves", "ail");
        add("tomato", "Tomato", PRODUCE, "18", "0.9", "3.9", "0.2", Set.of(), "120", "tomato", null, "tomatoes", "tomate", "cherry tomatoes");
        add("tomato-canned", "Chopped tomatoes, canned", PANTRY, "21", "1.2", "3.5", "0.2", Set.of(), "400", "can", null, "chopped tomatoes", "canned tomatoes", "tomates concassees", "tinned tomatoes");
        add("tomato-paste", "Tomato paste", PANTRY, "82", "4.3", "19", "0.5", Set.of(), null, null, "1.1", "tomato puree", "concentre de tomate");
        add("passata", "Passata", PANTRY, "30", "1.4", "5.5", "0.2", Set.of(), null, null, "1.03", "tomato sauce", "coulis de tomate");
        add("bell-pepper", "Bell pepper", PRODUCE, "26", "1", "6", "0.3", Set.of(), "160", "pepper", null, "pepper", "peppers", "red pepper", "poivron");
        add("zucchini", "Zucchini", PRODUCE, "17", "1.2", "3.1", "0.3", Set.of(), "200", "zucchini", null, "courgette", "courgettes");
        add("broccoli", "Broccoli", PRODUCE, "34", "2.8", "7", "0.4", Set.of(), "300", "head", null, "brocoli");
        add("spinach", "Spinach", PRODUCE, "23", "2.9", "3.6", "0.4", Set.of(), null, null, null, "epinards", "baby spinach");
        add("carrot", "Carrot", PRODUCE, "41", "0.9", "10", "0.2", Set.of(), "70", "carrot", null, "carrots", "carotte", "carottes");
        add("mushrooms", "Mushrooms", PRODUCE, "22", "3.1", "3.3", "0.3", Set.of(), null, null, null, "mushroom", "champignons");
        add("green-beans", "Green beans", PRODUCE, "31", "1.8", "7", "0.2", Set.of(), null, null, null, "haricots verts");
        add("cucumber", "Cucumber", PRODUCE, "15", "0.7", "3.6", "0.1", Set.of(), "300", "cucumber", null, "concombre");
        add("lettuce", "Salad leaves", PRODUCE, "15", "1.4", "2.9", "0.2", Set.of(), null, null, null, "lettuce", "salad", "salade", "rocket");
        add("eggplant", "Eggplant", PRODUCE, "25", "1", "6", "0.2", Set.of(), "300", "eggplant", null, "aubergine");
        add("peas-frozen", "Peas, frozen", FROZEN, "81", "5.4", "14", "0.4", Set.of(), null, null, null, "peas", "petits pois");
        add("sweetcorn", "Sweetcorn, canned", PANTRY, "80", "2.5", "15", "1.2", Set.of(), null, null, null, "corn", "mais");
        add("avocado", "Avocado", PRODUCE, "160", "2", "8.5", "14.7", Set.of(), "150", "avocado", null, "avocat");
        add("lemon", "Lemon", PRODUCE, "29", "1.1", "9", "0.3", Set.of(), "100", "lemon", null, "citron", "lemon juice");
        add("banana", "Banana", PRODUCE, "89", "1.1", "23", "0.3", Set.of(), "120", "banana", null, "bananas", "banane");
        add("apple", "Apple", PRODUCE, "52", "0.3", "14", "0.2", Set.of(), "180", "apple", null, "apples", "pomme");
        add("berries-frozen", "Berries, frozen", FROZEN, "50", "0.8", "11", "0.4", Set.of(), null, null, null, "berries", "blueberries", "raspberries", "fruits rouges");
        add("dates", "Dates", PANTRY, "282", "2.5", "75", "0.4", Set.of(), "8", "date", null, "dattes");
        add("olive-oil", "Olive oil", PANTRY, "884", "0", "0", "100", Set.of(), null, null, "0.92", "huile d olive", "oil");
        add("vegetable-oil", "Vegetable oil", PANTRY, "884", "0", "0", "100", Set.of(), null, null, "0.92", "sunflower oil", "rapeseed oil", "huile");
        add("peanut-butter", "Peanut butter", PANTRY, "588", "25", "20", "50", Set.of(NUTS), null, null, null, "beurre de cacahuete");
        add("almonds", "Almonds", PANTRY, "579", "21", "22", "50", Set.of(NUTS), null, null, null, "amandes");
        add("walnuts", "Walnuts", PANTRY, "654", "15", "14", "65", Set.of(NUTS), null, null, null, "noix");
        add("honey", "Honey", PANTRY, "304", "0.3", "82", "0", Set.of(), null, null, "1.42", "miel");
        add("sugar", "Sugar", PANTRY, "400", "0", "100", "0", Set.of(), null, null, null, "sucre");
        add("soy-sauce", "Soy sauce", PANTRY, "53", "8", "5", "0.6", Set.of(GLUTEN), null, null, "1.1", "sauce soja");
        add("coconut-milk", "Coconut milk, canned", PANTRY, "197", "2", "2.8", "21", Set.of(), "400", "can", "1", "lait de coco");
        add("stock-cube", "Stock cube", PANTRY, "250", "10", "25", "12", Set.of(), "10", "cube", null, "bouillon cube", "bouillon", "stock");
        add("pesto", "Pesto", PANTRY, "450", "5", "6", "45", Set.of(LACTOSE, NUTS), null, null, null);
        add("hummus", "Hummus", PANTRY, "166", "7.9", "14", "9.6", Set.of(), null, null, null, "houmous");
        add("mayonnaise", "Mayonnaise", PANTRY, "680", "1", "0.6", "75", Set.of(EGGS), null, null, null, "mayo");
        add("ketchup", "Ketchup", PANTRY, "112", "1.3", "26", "0.2", Set.of(), null, null, null, "tomato ketchup");
        add("dark-chocolate", "Dark chocolate (70%)", PANTRY, "600", "8", "46", "43", Set.of(), null, null, null, "chocolate", "chocolat noir");
        add("white-wine", "White wine (for cooking)", PANTRY, "82", "0.1", "2.6", "0", Set.of(ALCOHOL), null, null, "0.99", "wine", "vin blanc");
        add("salt", "Salt", PANTRY, "0", "0", "0", "0", Set.of(), null, null, null, "sel");
        add("spices", "Spices and herbs", PANTRY, "0", "0", "0", "0", Set.of(), null, null, null, "pepper ground", "black pepper", "paprika", "cumin", "curry powder", "oregano", "herbs", "parsley", "coriander", "basil", "thyme", "chili", "cinnamon", "ginger", "turmeric", "spice");
    }

    private FoodCatalog() {
    }

    private static void add(String id, String name, FoodCategory category, String kcal, String protein, String carbs,
                            String fat, Set<FoodTag> tags, String gramsPerPiece, String pieceName, String gramsPerMl,
                            String... aliases) {
        if (BY_ID.containsKey(id)) {
            throw new IllegalStateException("Duplicate food id " + id);
        }
        BY_ID.put(id, new Food(id, name, category, new BigDecimal(kcal), new BigDecimal(protein), new BigDecimal(carbs),
                new BigDecimal(fat), tags, gramsPerPiece == null ? null : new BigDecimal(gramsPerPiece), pieceName,
                gramsPerMl == null ? null : new BigDecimal(gramsPerMl), List.of(aliases), false));
    }

    public static Optional<Food> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Collection<Food> all() {
        return BY_ID.values();
    }
}
