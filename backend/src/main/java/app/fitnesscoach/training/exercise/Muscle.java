package app.fitnesscoach.training.exercise;

public enum Muscle {
    CHEST("Chest"),
    LATS("Lats"),
    UPPER_BACK("Upper back"),
    FRONT_DELTS("Front delts"),
    SIDE_DELTS("Side delts"),
    REAR_DELTS("Rear delts"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    FOREARMS("Forearms"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    ADDUCTORS("Adductors"),
    CALVES("Calves"),
    ABS("Abs"),
    LOWER_BACK("Lower back");

    private final String label;

    Muscle(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
