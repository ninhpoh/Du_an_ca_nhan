export interface ActivityFormValues {
  title: string
  startTime: string
  endTime: string
  location: string
  estimatedCost: string
  description: string
  notes: string
}

export type ActivityFormErrorCode =
  | "titleRequired"
  | "titleMax"
  | "startTimeRequired"
  | "endTimeRequired"
  | "endTimeBeforeStart"
  | "costInvalid"

export interface ActivityFormErrors {
  title?: ActivityFormErrorCode
  startTime?: ActivityFormErrorCode
  endTime?: ActivityFormErrorCode
  estimatedCost?: ActivityFormErrorCode
}

const LOCATION_PREFIX = "Địa điểm:"

function timeToMinutes(value: string): number {
  const [hours = "0", minutes = "0"] = value.split(":")
  return Number(hours) * 60 + Number(minutes)
}

export function validateActivityForm(values: ActivityFormValues): ActivityFormErrors {
  const errors: ActivityFormErrors = {}
  const trimmedTitle = values.title.trim()

  if (!trimmedTitle) {
    errors.title = "titleRequired"
  } else if (trimmedTitle.length > 200) {
    errors.title = "titleMax"
  }

  const start = values.startTime.trim()
  const end = values.endTime.trim()

  if (!start) {
    errors.startTime = "startTimeRequired"
  }
  if (!end) {
    errors.endTime = "endTimeRequired"
  } else if (start && timeToMinutes(end) <= timeToMinutes(start)) {
    errors.endTime = "endTimeBeforeStart"
  }

  const trimmedCost = values.estimatedCost.trim()
  if (trimmedCost !== "") {
    const parsed = Number(trimmedCost)
    if (!Number.isFinite(parsed) || parsed < 0) {
      errors.estimatedCost = "costInvalid"
    }
  }

  return errors
}

export function extractUserNotes(rawNotes: string | null | undefined): string {
  if (!rawNotes) return ""
  const trimmed = rawNotes.trim()
  if (!trimmed) return ""
  if (!trimmed.startsWith(LOCATION_PREFIX)) {
    return trimmed
  }
  const afterPrefix = trimmed.slice(LOCATION_PREFIX.length)
  const pipeIndex = afterPrefix.indexOf("|")
  if (pipeIndex < 0) {
    return ""
  }
  return afterPrefix.slice(pipeIndex + 1).trim()
}
