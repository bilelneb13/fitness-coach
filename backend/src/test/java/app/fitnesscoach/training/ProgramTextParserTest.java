package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.program.ProgramTextParser;
import app.fitnesscoach.training.program.ProgramTextParser.ParsedExercise;
import app.fitnesscoach.training.program.ProgramTextParser.ParsedProgram;
import org.junit.jupiter.api.Test;

class ProgramTextParserTest {

    @Test
    void readsDaysAndCommonWritingStyles() {
        ParsedProgram p = ProgramTextParser.parse("""
                Bilel's split

                Day 1 - Push
                Bench press 4x6-8
                - Incline dumbbell press: 3 x 8–12, rest 2 min
                Lateral raise 3 sets of 15
                Triceps pushdown 3×10 to 12 (90s)

                Day 2 - Pull:
                1. Pull-ups 4x8
                T-bar row 3x10-12
                """);

        assertThat(p.name()).isEqualTo("Bilel's split");
        assertThat(p.days()).hasSize(2);
        assertThat(p.days().get(0).name()).isEqualTo("Day 1 - Push");
        assertThat(p.days().get(1).name()).isEqualTo("Day 2 - Pull");

        var push = p.days().get(0).exercises();
        assertThat(push).extracting(ParsedExercise::name)
                .containsExactly("Bench press", "Incline dumbbell press", "Lateral raise", "Triceps pushdown");
        assertThat(push.get(0)).extracting(ParsedExercise::sets, ParsedExercise::repMin, ParsedExercise::repMax)
                .containsExactly(4, 6, 8);
        assertThat(push.get(1).restSeconds()).isEqualTo(120);
        assertThat(push.get(2)).extracting(ParsedExercise::sets, ParsedExercise::repMin, ParsedExercise::repMax)
                .containsExactly(3, 15, 15);
        assertThat(push.get(3).repMax()).isEqualTo(12);
        assertThat(push.get(3).restSeconds()).isEqualTo(90);

        var pull = p.days().get(1).exercises();
        assertThat(pull).extracting(ParsedExercise::name).containsExactly("Pull-ups", "T-bar row");
    }

    @Test
    void exercisesBeforeAnyHeaderGoInDayOne() {
        ParsedProgram p = ProgramTextParser.parse("Squat 5x5\nLeg curl 3x12");
        assertThat(p.days()).hasSize(1);
        assertThat(p.days().get(0).name()).isEqualTo("Day 1");
        assertThat(p.name()).isNull();
    }

    @Test
    void impossibleNumbersAreNotExercises() {
        ParsedProgram p = ProgramTextParser.parse("Day A\nCurl 3x12-8\nSquat 3x5");
        assertThat(p.days().get(0).exercises()).extracting(ParsedExercise::name).containsExactly("Squat");
    }

    @Test
    void emptyTextGivesNoDays() {
        assertThat(ProgramTextParser.parse("").days()).isEmpty();
        assertThat(ProgramTextParser.parse(null).days()).isEmpty();
    }
}
