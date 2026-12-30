import { useEffect, useId, useRef, useState, type FormEvent, type KeyboardEvent } from "react"
import { AlertCircle, AlertTriangle, Loader2, X } from "lucide-react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useI18n } from "@/i18n/useI18n"
import { ApiError } from "@/services/api-client"
import {
  tripApi,
  type TripDetailResponse,
  type TripStatus,
  type TripUpdateResponse,
  type UpdateTripPayload,
} from "@/services/trip-api"

type EditField =
  | "name"
  | "origin"
  | "startDate"
  | "endDate"
  | "budget"
  | "numberOfPeople"
  | "travelStyle"
  | "status"

type FieldErrors = Partial<Record<EditField, string>>

const EDIT_FIELDS: EditField[] = [
  "name",
  "origin",
  "startDate",
  "endDate",
  "budget",
  "numberOfPeople",
  "travelStyle",
  "status",
]

const STATUS_OPTIONS: TripStatus[] = ["DRAFT", "PLANNED", "COMPLETED", "CANCELLED"]

export function EditTripDialog({
  trip,
  open,
  onClose,
  onUpdated,
}: {
  trip: TripDetailResponse
  open: boolean
  onClose: () => void
  onUpdated: (updated: TripUpdateResponse) => void
}) {
  const { t } = useI18n()
  const baseId = useId()
  const titleId = `${baseId}-title`
  const descriptionId = `${baseId}-description`

  const nameId = `${baseId}-name`
  const originId = `${baseId}-origin`
  const startDateId = `${baseId}-start-date`
  const endDateId = `${baseId}-end-date`
  const budgetId = `${baseId}-budget`
  const currencyId = `${baseId}-currency`
  const peopleId = `${baseId}-people`
  const travelStyleId = `${baseId}-travel-style`
  const statusId = `${baseId}-status`

  const dialogRef = useRef<HTMLDivElement>(null)
  const nameInputRef = useRef<HTMLInputElement>(null)
  const onCloseRef = useRef(onClose)

  const [name, setName] = useState(trip.name)
  const [origin, setOrigin] = useState(trip.origin ?? "")
  const [startDate, setStartDate] = useState(trip.startDate)
  const [endDate, setEndDate] = useState(trip.endDate)
  const [budget, setBudget] = useState(String(trip.budget))
  const [currency, setCurrency] = useState(trip.currency)
  const [numberOfPeople, setNumberOfPeople] = useState(String(trip.numberOfPeople))
  const [travelStyle, setTravelStyle] = useState(trip.travelStyle ?? "")
  const [status, setStatus] = useState<TripStatus>(
    STATUS_OPTIONS.includes(trip.status as TripStatus) ? (trip.status as TripStatus) : "DRAFT"
  )
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  useEffect(() => {
    onCloseRef.current = onClose
  }, [onClose])

  useEffect(() => {
    const previouslyFocused =
      document.activeElement instanceof HTMLElement ? document.activeElement : null
    nameInputRef.current?.focus()
    const handleKey = (event: globalThis.KeyboardEvent) => {
      if (event.key === "Escape") {
        event.preventDefault()
        onCloseRef.current()
      }
    }
    document.addEventListener("keydown", handleKey)
    return () => {
      document.removeEventListener("keydown", handleKey)
      previouslyFocused?.focus()
    }
  }, [])

  if (!open) {
    return null
  }

  const clearFieldError = (field: EditField) => {
    setFieldErrors((prev) => {
      if (!prev[field]) {
        return prev
      }
      const next = { ...prev }
      delete next[field]
      return next
    })
  }

  const validate = (): FieldErrors => {
    const errors: FieldErrors = {}
    const trimmedName = name.trim()
    if (!trimmedName) {
      errors.name = t("tripEdit.errors.nameRequired")
    } else if (trimmedName.length > 200) {
      errors.name = t("tripEdit.errors.nameMax")
    }
    if (!startDate) {
      errors.startDate = t("tripEdit.errors.startDateRequired")
    }
    if (!endDate) {
      errors.endDate = t("tripEdit.errors.endDateRequired")
    } else if (startDate && endDate < startDate) {
      errors.endDate = t("tripEdit.errors.endDateBeforeStart")
    }
    if (!budget.trim()) {
      errors.budget = t("tripEdit.errors.budgetRequired")
    } else {
      const parsedBudget = Number(budget)
      if (!Number.isFinite(parsedBudget) || parsedBudget <= 0) {
        errors.budget = t("tripEdit.errors.budgetMin")
      }
    }
    const parsedPeople = Number(numberOfPeople)
    if (!Number.isInteger(parsedPeople) || parsedPeople < 1) {
      errors.numberOfPeople = t("tripEdit.errors.numberOfPeopleMin")
    }
    return errors
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting) {
      return
    }
    setFormError(null)
    const errors = validate()
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors)
      return
    }
    setFieldErrors({})
    setIsSubmitting(true)

    const payload: UpdateTripPayload = {
      name: name.trim(),
      origin: origin.trim(),
      startDate,
      endDate,
      budget: Number(budget),
      currency,
      numberOfPeople: Number(numberOfPeople),
      travelStyle: travelStyle.trim(),
      status,
    }

    try {
      const updated = await tripApi.updateTrip(trip.id, payload)
      onUpdated(updated)
    } catch (error) {
      if (error instanceof ApiError) {
        const mapped: FieldErrors = {}
        for (const issue of error.details) {
          if ((EDIT_FIELDS as string[]).includes(issue.field)) {
            mapped[issue.field as EditField] = issue.issue
          }
        }
        if (Object.keys(mapped).length > 0) {
          setFieldErrors(mapped)
          setFormError(error.message || t("tripEdit.errors.generic"))
        } else {
          setFormError(
            error.message
              ? `${error.message} (${error.code})`
              : t("tripEdit.errors.generic")
          )
        }
      } else {
        setFormError(t("tripEdit.errors.generic"))
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleDialogKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key !== "Tab") {
      return
    }
    const dialog = dialogRef.current
    if (!dialog) {
      return
    }
    const focusable = Array.from(
      dialog.querySelectorAll<HTMLElement>(
        'button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [href], [tabindex]:not([tabindex="-1"])'
      )
    )
    if (focusable.length === 0) {
      return
    }
    const first = focusable[0]
    const last = focusable[focusable.length - 1]
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault()
      first.focus()
    }
  }

  const isDateShrunk =
    (startDate !== "" && startDate > trip.startDate) ||
    (endDate !== "" && endDate < trip.endDate)

  const renderFieldError = (field: EditField, fieldId: string) =>
    fieldErrors[field] ? (
      <p
        id={`${fieldId}-error`}
        role="alert"
        className="flex items-center gap-1.5 text-xs text-destructive"
      >
        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
        <span>{fieldErrors[field]}</span>
      </p>
    ) : null

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-foreground/50 p-4"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose()
        }
      }}
    >
      <div
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        aria-describedby={descriptionId}
        onKeyDown={handleDialogKeyDown}
        className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-3xl border border-border bg-card shadow-lg"
      >
        <div className="flex items-start justify-between gap-4 border-b border-border px-6 py-4">
          <div className="min-w-0">
            <h2 id={titleId} className="font-heading text-xl font-semibold">
              {t("tripEdit.title")}
            </h2>
            <p id={descriptionId} className="mt-1 text-sm text-muted-foreground">
              {t("tripEdit.description")}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            disabled={isSubmitting}
            aria-label={t("tripEdit.closeLabel")}
            className="inline-flex size-11 shrink-0 items-center justify-center rounded-xl text-muted-foreground transition-colors motion-reduce:transition-none hover:bg-secondary hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:opacity-50"
          >
            <X aria-hidden="true" className="size-5" />
          </button>
        </div>

        <form noValidate onSubmit={handleSubmit} className="flex flex-col overflow-y-auto">
          <div className="flex flex-col gap-4 px-6 py-5">
            {formError && (
              <div
                role="alert"
                className="flex items-start gap-2.5 rounded-xl border border-destructive/40 bg-destructive/10 px-3.5 py-2.5 text-sm text-destructive"
              >
                <AlertCircle aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                <span>{formError}</span>
              </div>
            )}

            {isDateShrunk && (
              <div
                role="status"
                className="flex items-start gap-2.5 rounded-xl border border-accent/60 bg-accent/15 px-3.5 py-2.5 text-sm text-foreground"
              >
                <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
                <span>{t("tripEdit.dateShrinkWarning")}</span>
              </div>
            )}

            {trip.destinationName && (
              <p className="text-sm text-muted-foreground">
                {t("tripEdit.fields.destination")}:{" "}
                <span className="font-medium text-foreground">{trip.destinationName}</span>
              </p>
            )}

            <div className="flex flex-col gap-1.5">
              <label htmlFor={nameId} className="text-sm font-medium text-foreground">
                {t("tripEdit.fields.name")}
              </label>
              <Input
                ref={nameInputRef}
                id={nameId}
                name="name"
                type="text"
                placeholder={t("tripEdit.placeholders.name")}
                value={name}
                disabled={isSubmitting}
                aria-invalid={Boolean(fieldErrors.name)}
                aria-describedby={fieldErrors.name ? `${nameId}-error` : undefined}
                onChange={(event) => {
                  setName(event.target.value)
                  clearFieldError("name")
                }}
                className="h-11"
              />
              {renderFieldError("name", nameId)}
            </div>

            <div className="flex flex-col gap-1.5">
              <label htmlFor={originId} className="text-sm font-medium text-foreground">
                {t("tripEdit.fields.origin")}
              </label>
              <Input
                id={originId}
                name="origin"
                type="text"
                placeholder={t("tripEdit.placeholders.origin")}
                value={origin}
                disabled={isSubmitting}
                aria-invalid={Boolean(fieldErrors.origin)}
                aria-describedby={fieldErrors.origin ? `${originId}-error` : undefined}
                onChange={(event) => {
                  setOrigin(event.target.value)
                  clearFieldError("origin")
                }}
                className="h-11"
              />
              {renderFieldError("origin", originId)}
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="flex flex-col gap-1.5">
                <label htmlFor={startDateId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.startDate")}
                </label>
                <Input
                  id={startDateId}
                  name="startDate"
                  type="date"
                  value={startDate}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(fieldErrors.startDate)}
                  aria-describedby={fieldErrors.startDate ? `${startDateId}-error` : undefined}
                  onChange={(event) => {
                    setStartDate(event.target.value)
                    clearFieldError("startDate")
                    clearFieldError("endDate")
                  }}
                  className="h-11"
                />
                {renderFieldError("startDate", startDateId)}
              </div>

              <div className="flex flex-col gap-1.5">
                <label htmlFor={endDateId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.endDate")}
                </label>
                <Input
                  id={endDateId}
                  name="endDate"
                  type="date"
                  min={startDate || undefined}
                  value={endDate}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(fieldErrors.endDate)}
                  aria-describedby={fieldErrors.endDate ? `${endDateId}-error` : undefined}
                  onChange={(event) => {
                    setEndDate(event.target.value)
                    clearFieldError("endDate")
                  }}
                  className="h-11"
                />
                {renderFieldError("endDate", endDateId)}
              </div>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div className="flex flex-col gap-1.5 sm:col-span-2">
                <label htmlFor={budgetId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.budget")}
                </label>
                <Input
                  id={budgetId}
                  name="budget"
                  type="number"
                  min={1}
                  step="1000"
                  value={budget}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(fieldErrors.budget)}
                  aria-describedby={fieldErrors.budget ? `${budgetId}-error` : undefined}
                  onChange={(event) => {
                    setBudget(event.target.value)
                    clearFieldError("budget")
                  }}
                  className="h-11 tabular-nums"
                />
                {renderFieldError("budget", budgetId)}
              </div>

              <div className="flex flex-col gap-1.5">
                <label htmlFor={currencyId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.currency")}
                </label>
                <select
                  id={currencyId}
                  name="currency"
                  value={currency}
                  disabled={isSubmitting}
                  onChange={(event) => setCurrency(event.target.value)}
                  className="h-11 rounded-md border border-input bg-transparent px-3 text-sm shadow-xs outline-none focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <option value="VND">VND</option>
                  <option value="USD">USD</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="flex flex-col gap-1.5">
                <label htmlFor={peopleId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.numberOfPeople")}
                </label>
                <Input
                  id={peopleId}
                  name="numberOfPeople"
                  type="number"
                  min={1}
                  step={1}
                  value={numberOfPeople}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(fieldErrors.numberOfPeople)}
                  aria-describedby={
                    fieldErrors.numberOfPeople ? `${peopleId}-error` : undefined
                  }
                  onChange={(event) => {
                    setNumberOfPeople(event.target.value)
                    clearFieldError("numberOfPeople")
                  }}
                  className="h-11 tabular-nums"
                />
                {renderFieldError("numberOfPeople", peopleId)}
              </div>

              <div className="flex flex-col gap-1.5">
                <label htmlFor={statusId} className="text-sm font-medium text-foreground">
                  {t("tripEdit.fields.status")}
                </label>
                <select
                  id={statusId}
                  name="status"
                  value={status}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(fieldErrors.status)}
                  aria-describedby={fieldErrors.status ? `${statusId}-error` : undefined}
                  onChange={(event) => {
                    setStatus(event.target.value as TripStatus)
                    clearFieldError("status")
                  }}
                  className="h-11 rounded-md border border-input bg-transparent px-3 text-sm shadow-xs outline-none focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {STATUS_OPTIONS.map((option) => (
                    <option key={option} value={option}>
                      {t(`dashboard.statuses.${option}`)}
                    </option>
                  ))}
                </select>
                {renderFieldError("status", statusId)}
              </div>
            </div>

            <div className="flex flex-col gap-1.5">
              <label htmlFor={travelStyleId} className="text-sm font-medium text-foreground">
                {t("tripEdit.fields.travelStyle")}
              </label>
              <Input
                id={travelStyleId}
                name="travelStyle"
                type="text"
                placeholder={t("tripEdit.placeholders.travelStyle")}
                value={travelStyle}
                disabled={isSubmitting}
                aria-invalid={Boolean(fieldErrors.travelStyle)}
                aria-describedby={
                  fieldErrors.travelStyle ? `${travelStyleId}-error` : undefined
                }
                onChange={(event) => {
                  setTravelStyle(event.target.value)
                  clearFieldError("travelStyle")
                }}
                className="h-11"
              />
              {renderFieldError("travelStyle", travelStyleId)}
            </div>
          </div>

          <div className="flex flex-col-reverse gap-3 border-t border-border px-6 py-4 sm:flex-row sm:justify-end">
            <Button
              type="button"
              variant="outline"
              disabled={isSubmitting}
              onClick={onClose}
              className="min-h-[44px]"
            >
              {t("tripEdit.cancelButton")}
            </Button>
            <Button type="submit" disabled={isSubmitting} className="min-h-[44px]">
              {isSubmitting && (
                <Loader2
                  aria-hidden="true"
                  className="size-4 animate-spin motion-reduce:animate-none"
                />
              )}
              <span>
                {isSubmitting ? t("tripEdit.submittingButton") : t("tripEdit.submitButton")}
              </span>
            </Button>
          </div>
        </form>
      </div>
    </div>
  )
}
