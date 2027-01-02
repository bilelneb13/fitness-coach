# Train flow decisions

What was agreed with Bilel in the question rounds on the Train flow (January 1, 2027) and after the first try (January 2, 2027).
Terms are defined in [GLOSSARY.md](../GLOSSARY.md). Decisions that are hard to undo have their own note in [adr/](adr/).

## Scope and look

- The redesign covers Train and the first-run setup. Today, Food and Progress follow later in the same style.
- The Train home page keeps its layout for now.
- Dark, photo-led, big numbers, one accent colour. Tailwind with shadcn/ui, Lucide and Motion ([ADR 0001](adr/0001-tailwind-and-shadcn-for-the-web-app.md)).
- English only, dates included.

## The workout

- A workout is a **list of exercises**, not one exercise per screen. Sets are logged in the row, and one row is open at a time.
- The warm-up comes first, cardio and stretching last, as rows that show whether they were done.
- "Swap" is called "Machine busy? Change exercise", with "Just today" as the default or "Always in my program".
- Logging stays fast: weight, reps and one button. Everything else is behind "Set options".
- Finishing with sets missing asks once.
- An exercise added on the spot can be removed again.
- A finished workout can't get new sets. It lists every set done, a set can still be corrected, and it opens from Recent.
- A past workout can be deleted. This is a beta: Bilel decides later whether it stays.

## Sets

- Set types are Normal, Warm-up and Drop Set. Raising the weight from set to set is normal training and has no type.
- Effort is optional: to failure, 1, 2 or 3+ reps left.
- Two kinds of hold: a pause inside each rep, and a timed hold in seconds.
- Both sides, one side at a time, or alternating. Left and right can differ.
- Warm-up sets and the drops after the first weight don't count towards bests.

## Weight and machines

- History, targets and bests are kept per machine ([ADR 0003](adr/0003-history-is-kept-per-machine.md)).
- Add-on weights are entered once per machine, then added with one tap.
- The weight step is kept per machine, from 0.5 kg up, and any weight can be typed.
- The entry follows the equipment: plates per side for a barbell, weight per hand for dumbbells, added or helping weight for bodyweight.

## Rest

- Each set records the rest before it, and the log shows it.
- Nothing has to be tapped. The rest is the time since the last set, minus an estimate of the set itself. This replaced the "Start next set" button, which was easy to forget.
- The timer is one line that counts up. Tapping it opens the strip of rest times.

## Exercises

- The list is as complete as possible. Knowing and tracking the exercise comes before having a photo of it.
- Exercises are found by muscle, then by part of the muscle where there is evidence that the choice matters ([research](research/training-strategies.md)).
- Details show photos, steps, common mistakes, muscles worked and own history ([ADR 0002](adr/0002-exercise-photos-from-free-exercise-db.md)).

## Warm-up and stretching

- Each area (upper, lower, chest and so on) has its own routine before and after the workout.
- Every drill has an explanation, and a photo when a good one exists.
- Drills can be added, removed and reordered, and there is a short version.

## Comparing workouts

- Better in any one of strength, total reps, total weight or time counts as progress, without a clear drop in strength ([ADR 0004](adr/0004-progress-is-better-in-any-one-way.md)).
- Workouts in similar conditions are compared first: time of day, and how long ago the last meal was. Numbers are never corrected for conditions.

## First-run setup

- One question per screen: goal, experience, days a week, usual training time, program. Each can be skipped.
- Existing accounts and workouts are kept.

## Agreed, but not built yet

- The end summary shows duration, sets and how many exercises improved. Total weight lifted, new bests and next time's weights are missing.
- A timer for timed holds such as planks. The seconds are typed in.
- Next time's target still looks only at the sets done at the heaviest weight. The agreement was to compare each set with the same set last time.
