import type { Program } from '../../lib/training'
import { training } from '../../lib/training'
import { ProgramForm, type Draft } from './ProgramForm'

export function programToDraft(p: Program): Draft {
  return {
    name: p.name,
    days: p.days.map((d) => ({
      id: d.id,
      name: d.name,
      cardioFinisher: d.cardioFinisher,
      slots: d.slots.map((s) => ({ id: s.id, exercise: s.exercise, sets: s.sets, repMin: s.repMin, repMax: s.repMax, restSeconds: s.restSeconds })),
    })),
  }
}

/** Edit your program. Exercises keep their history when you change sets or swap them. */
export function ProgramEditor({ program, onDone }: { program: Program; onDone: () => void }) {
  return (
    <ProgramForm
      initial={programToDraft(program)}
      saveLabel="Save program"
      onCancel={onDone}
      onSave={async (input) => {
        await training.updateProgram(program.id, input)
        onDone()
      }}
    />
  )
}
