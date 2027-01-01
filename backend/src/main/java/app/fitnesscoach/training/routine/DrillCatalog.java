package app.fitnesscoach.training.routine;

import static app.fitnesscoach.training.routine.Phase.AFTER;
import static app.fitnesscoach.training.routine.Phase.BEFORE;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Every drill the app knows, and the routine it suggests for each area. */
public final class DrillCatalog {

    private static final Map<String, Drill> DRILLS = new LinkedHashMap<>();

    static {
        // Before: upper body
        timed("arm-circles", "Arm circles", BEFORE, 30, false, "Small circles first, then bigger",
                "Around the shoulders, getting warm",
                "Stand tall with your arms straight out to the sides.",
                "Draw small circles with your hands and make them bigger little by little.",
                "Halfway through, change direction.");
        reps("open-arm-swings", "Open-arm swings", BEFORE, 10, false, "Smooth swings, no jerking",
                "Across the chest and the front of the shoulders",
                "Stand with your arms straight in front of you, hands together.",
                "Swing both arms out to the sides as far as is comfortable.",
                "Bring them back in and repeat, a little wider each time.");
        reps("overhead-arm-swings", "Overhead arm swings", BEFORE, 10, false, "Ribs stay down as the arms go up",
                "In the shoulders and the sides of the back",
                "Stand with your arms hanging by your sides.",
                "Swing both straight arms forward and up over your head.",
                "Let them come back down and repeat, a little higher each time.");
        reps("elbow-circles", "Elbow circles", BEFORE, 10, false, "Big, slow circles",
                "In the shoulders and between the shoulder blades",
                "Put your fingertips on your shoulders with your elbows out to the sides.",
                "Draw a big circle with both elbows: forward, up, back and down.",
                "Do half of the circles in each direction.");
        reps("cat-cow", "Cat-cow", BEFORE, 8, false, "Move slowly with your breath",
                "Along the whole spine",
                "Go on your hands and knees, hands under your shoulders and knees under your hips.",
                "Breathe out, round your back toward the ceiling and let your head drop.",
                "Breathe in, let your belly sink and look slightly forward. That is one rep.");
        reps("band-pull-aparts", "Band pull-aparts", BEFORE, 15, false, "Squeeze the shoulder blades together",
                "Between the shoulder blades and at the back of the shoulders",
                "Hold a light band in front of you at shoulder height, arms straight.",
                "Pull your hands apart until the band touches your chest.",
                "Come back slowly without letting the band snap.");
        reps("band-external-rotation", "Band outward rotation", BEFORE, 12, true, "Elbow glued to your side",
                "Deep at the back of the shoulder",
                "Fix a light band at elbow height and stand side-on to it. Hold it with the hand that is further away.",
                "Bend that elbow to 90 degrees and keep it against your side.",
                "Turn your forearm outward, away from the band, then come back slowly.");
        reps("scapular-pull-ups", "Shoulder-blade pull-ups", BEFORE, 8, false, "Arms stay straight",
                "Under the armpits and in the middle of the back",
                "Hang from a pull-up bar with straight arms. Keep your feet on a box if that is too hard.",
                "Without bending your elbows, pull your shoulders down, away from your ears. Your body rises a few centimetres.",
                "Pause for a second, then relax back into the hang.");
        reps("easy-push-ups", "Easy push-ups", BEFORE, 8, false, "Stop well before it gets hard",
                "In the chest, shoulders and arms, as light work",
                "Put your hands on the floor, slightly wider than your shoulders. Use your knees or a bench to make it easier.",
                "Keep your body in one straight line and lower your chest slowly.",
                "Push back up smoothly.");
        reps("standing-twists", "Slow standing twists", BEFORE, 8, true, "Turn from the upper back, hips face forward",
                "Around the waist and the middle of the back",
                "Stand with your feet shoulder-width apart and your hands on your hips.",
                "Turn your chest to one side as far as is comfortable.",
                "Come back to the middle, then turn to the other side.");
        timed("wrist-circles", "Wrist circles", BEFORE, 20, false, "Loose hands, both directions",
                "Around the wrists and forearms",
                "Hold your arms out with relaxed hands.",
                "Draw circles with your hands, moving only the wrists.",
                "Halfway through, change direction.");

        // Before: lower body
        reps("leg-swings-front", "Leg swings, front to back", BEFORE, 10, true, "Swing from the hip, stay tall",
                "At the back of the thigh and the front of the hip",
                "Hold on to a rack or a wall with one hand.",
                "Swing the outside leg forward and back like a pendulum.",
                "Start low and let it go a little higher each time. Then change legs.");
        reps("leg-swings-side", "Leg swings, side to side", BEFORE, 10, true, "Keep your hips facing forward",
                "On the inside and the outside of the hip",
                "Face a rack or a wall and hold on to it.",
                "Swing one leg out to the side, then across in front of the other leg.",
                "Go a little wider each time. Then change legs.");
        reps("hip-circles", "Standing hip circles", BEFORE, 8, true, "Make the biggest circle you can control",
                "Deep around the hip joint",
                "Stand on one leg and hold on to something.",
                "Lift the other knee to hip height in front of you.",
                "Open the knee out to the side, then bring it down and back around. Then change legs.");
        reps("bodyweight-squats", "Slow bodyweight squats", BEFORE, 10, false, "Knees follow the toes, heels stay down",
                "In the thighs, hips and ankles",
                "Stand with your feet about shoulder-width apart, toes turned out a little.",
                "Sit down between your hips as deep as you can with your heels on the floor.",
                "Pause for a second at the bottom, then stand up.");
        reps("glute-bridge", "Glute bridge", BEFORE, 12, false, "Squeeze for 2 seconds at the top",
                "In the buttocks, not in the lower back",
                "Lie on your back with your knees bent and your feet flat, close to your hips.",
                "Push through your heels and lift your hips until your body is straight from shoulders to knees.",
                "Hold for 2 seconds, then lower slowly.");
        reps("lunge-reach", "Deep lunge with elbow reach", BEFORE, 4, true, "Long back leg, slow reach",
                "At the front of the back hip and inside the front thigh",
                "Take a long step forward and lower your back knee close to the floor.",
                "Put your hands on the floor and bring your elbow toward the inside of your front foot.",
                "Come back up and repeat. Then change legs.");
        reps("ankle-circles", "Ankle circles", BEFORE, 10, true, "Move only the foot",
                "Around the ankle",
                "Hold on to something and lift one foot just off the floor.",
                "Draw a big circle with your toes.",
                "Do half of the circles in each direction. Then change feet.");
        reps("lying-leg-straightening", "Lying leg straightening", BEFORE, 8, true, "The thigh stays still, only the knee moves",
                "At the back of the thigh",
                "Lie on your back and hold one thigh straight up with both hands, knee bent.",
                "Straighten that knee until you feel a light pull, and pause for a second.",
                "Bend it again and repeat. Then change legs.");

        // After: upper body
        timed("elbows-back-chest-stretch", "Elbows-back chest stretch", AFTER, 30, false, "Lift your chest, don't lean back",
                "Across the chest and the front of the shoulders",
                "Stand tall with both hands on your lower back, fingers pointing down.",
                "Pull your elbows back, as if they could touch behind you.",
                "Hold there and keep breathing.");
        timed("wall-lat-stretch", "Lat stretch at the wall", AFTER, 30, true, "Sink toward the arm",
                "Down the side of the back, below the armpit",
                "Stand facing a wall and put one bent forearm on it, above your head.",
                "Lean your body slowly toward that arm.",
                "Stop where you feel a clear stretch and hold. Then change arms.");
        timed("cross-body-shoulder-stretch", "Cross-body shoulder stretch", AFTER, 30, true, "Keep the shoulder low, away from the ear",
                "At the back of the shoulder",
                "Bring one straight arm across your chest.",
                "Use the other arm to press it gently toward you.",
                "Hold, then change arms.");
        timed("overhead-triceps-stretch", "Overhead triceps stretch", AFTER, 30, true, "Pull gently, head stays up",
                "At the back of the upper arm",
                "Lift one arm and bend it so your hand drops behind your head.",
                "Hold that elbow with the other hand.",
                "Pull it gently toward the middle and hold. Then change arms.");
        timed("childs-pose", "Child's pose", AFTER, 45, false, "Breathe out slowly and let yourself sink",
                "Along the back and the sides",
                "Kneel on a mat and sit back on your heels.",
                "Walk your hands forward and let your chest sink toward the floor.",
                "Rest your forehead on the mat and breathe slowly.");
        timed("upper-back-stretch", "Upper-back reach", AFTER, 30, false, "Push your hands away from you",
                "Between the shoulder blades",
                "Stand or sit and clasp your hands in front of you at shoulder height.",
                "Round your upper back and push your hands forward.",
                "Let your shoulder blades spread apart and hold.");
        timed("biceps-stretch", "Hands-behind-back biceps stretch", AFTER, 30, false, "Straight arms, tall chest",
                "At the front of the upper arms and shoulders",
                "Clasp your hands behind your back and straighten your arms.",
                "Turn your palms to face the floor.",
                "Lift your arms until you feel a stretch and hold.");
        timed("forearm-stretch", "Kneeling forearm stretch", AFTER, 30, false, "Palms stay flat",
                "On the inside of the forearms and wrists",
                "Kneel and put your palms on the floor with your fingers pointing back toward your knees.",
                "Lean your hips back slowly while your palms stay flat.",
                "Stop at a light stretch and hold.");
        timed("neck-stretch", "Side neck stretch", AFTER, 20, true, "Only the weight of your hand, no pulling",
                "Down the side of the neck",
                "Stand or sit tall with relaxed shoulders.",
                "Tilt your ear toward your shoulder and rest your hand on your head.",
                "Hold gently, then change sides.");
        timed("side-bend", "Standing side bend", AFTER, 30, true, "Bend sideways, not forward",
                "All along the side of the body",
                "Stand with your feet wider than your hips, one hand on your hip.",
                "Lift the other arm and put that hand behind your head.",
                "Lean toward the hand on your hip and hold. Then change sides.");

        // After: lower body
        timed("hip-flexor-stretch", "Kneeling hip flexor stretch", AFTER, 30, true, "Squeeze the buttock of the back leg",
                "At the front of the hip of the back leg",
                "Kneel on one knee with the other foot flat in front of you.",
                "Keep your chest up and shift your weight slowly forward.",
                "Hold where you feel the front of the hip open. Then change legs.");
        timed("lying-hamstring-stretch", "Lying hamstring stretch", AFTER, 30, true, "A slightly bent knee is fine",
                "At the back of the thigh",
                "Lie on your back with one knee bent and hold the other leg behind the thigh.",
                "Straighten the raised leg as far as you can without pain.",
                "Hold, then change legs.");
        timed("side-lying-quad-stretch", "Side-lying quad stretch", AFTER, 30, true, "Push the hip forward",
                "At the front of the thigh",
                "Lie on your side with the bottom knee bent in front of you.",
                "Bend your top knee and hold that foot behind you.",
                "Push your hip forward while you pull the foot toward you. Then change sides.");
        timed("figure-four-stretch", "Figure-four glute stretch", AFTER, 30, true, "Relax your neck and shoulders",
                "Deep in the buttock",
                "Lie on your back with your knees bent and put one ankle on the opposite knee.",
                "Hold behind the lower thigh and pull both legs toward your chest.",
                "Hold, then change sides.");
        timed("calf-stretch", "Calf stretch at the wall", AFTER, 30, true, "The back heel stays on the floor",
                "In the lower leg",
                "Stand facing a wall with your hands on it and one foot well behind the other.",
                "Keep the back leg straight and the heel down, and lean toward the wall.",
                "Hold, then change legs.");
        timed("seated-groin-stretch", "Seated groin stretch", AFTER, 30, false, "Let the knees fall, don't push them",
                "On the inside of the thighs",
                "Sit on the floor with the soles of your feet together.",
                "Let your knees drop out to the sides.",
                "Lean forward a little from your hips and hold.");
        timed("knee-across-body", "Knee across the body", AFTER, 30, true, "The far shoulder stays on the floor",
                "In the lower back and the outside of the hip",
                "Lie on your back with one leg straight and bend the other knee.",
                "Guide the bent knee across your body toward the floor with your hand.",
                "Hold and breathe, then change sides.");
    }

    private static final Map<Area, Map<Phase, List<String>>> SUGGESTED = Map.of(
            Area.UPPER, routine(
                    List.of("arm-circles", "band-pull-aparts", "easy-push-ups", "cat-cow", "scapular-pull-ups", "open-arm-swings"),
                    List.of("elbows-back-chest-stretch", "wall-lat-stretch", "cross-body-shoulder-stretch", "overhead-triceps-stretch", "childs-pose")),
            Area.LOWER, routine(
                    List.of("leg-swings-front", "bodyweight-squats", "glute-bridge", "lunge-reach", "hip-circles", "ankle-circles"),
                    List.of("hip-flexor-stretch", "lying-hamstring-stretch", "side-lying-quad-stretch", "figure-four-stretch", "calf-stretch")),
            Area.FULL_BODY, routine(
                    List.of("bodyweight-squats", "arm-circles", "lunge-reach", "band-pull-aparts", "glute-bridge", "cat-cow"),
                    List.of("hip-flexor-stretch", "elbows-back-chest-stretch", "lying-hamstring-stretch", "wall-lat-stretch", "childs-pose")),
            Area.CHEST, routine(
                    List.of("open-arm-swings", "band-pull-aparts", "easy-push-ups", "arm-circles", "band-external-rotation"),
                    List.of("elbows-back-chest-stretch", "cross-body-shoulder-stretch", "overhead-triceps-stretch")),
            Area.BACK, routine(
                    List.of("cat-cow", "overhead-arm-swings", "scapular-pull-ups", "standing-twists", "band-pull-aparts"),
                    List.of("wall-lat-stretch", "upper-back-stretch", "childs-pose", "biceps-stretch")),
            Area.SHOULDERS, routine(
                    List.of("arm-circles", "band-pull-aparts", "band-external-rotation", "elbow-circles", "overhead-arm-swings"),
                    List.of("cross-body-shoulder-stretch", "elbows-back-chest-stretch", "neck-stretch")),
            Area.ARMS, routine(
                    List.of("arm-circles", "wrist-circles", "elbow-circles", "band-pull-aparts"),
                    List.of("overhead-triceps-stretch", "biceps-stretch", "forearm-stretch")));

    private DrillCatalog() {
    }

    public static Collection<Drill> all() {
        return DRILLS.values();
    }

    public static Optional<Drill> find(String id) {
        return Optional.ofNullable(DRILLS.get(id));
    }

    public static List<String> suggested(Area area, Phase phase) {
        return SUGGESTED.get(area).get(phase);
    }

    private static Map<Phase, List<String>> routine(List<String> before, List<String> after) {
        return Map.of(BEFORE, before, AFTER, after);
    }

    private static void timed(String id, String name, Phase phase, int seconds, boolean perSide, String cue,
                              String feel, String... steps) {
        DRILLS.put(id, new Drill(id, name, phase, cue, List.of(steps), feel, null, seconds, perSide));
    }

    private static void reps(String id, String name, Phase phase, int reps, boolean perSide, String cue,
                             String feel, String... steps) {
        DRILLS.put(id, new Drill(id, name, phase, cue, List.of(steps), feel, reps, reps * 3, perSide));
    }
}
