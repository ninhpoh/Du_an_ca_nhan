import { type FormEvent, useEffect, useRef, useState } from "react"
import { AlertTriangle, RotateCw, X } from "lucide-react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { useI18n } from "@/i18n/useI18n"
import {
  validateActivityForm,
  type ActivityFormErrors,
  type ActivityFormValues,
} from "@/lib/activity-form-utils"
import { ApiError } from "@/services/api-client"
import type { ActivityUpsertPayload } from "@/services/itinerary-api"

const FOCUSABLE_SELECTOR =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

export interface ActivityFormDialogProps {
  mode: "create" | "edit"
  initialValues: ActivityFormValues
  onSubmit: (payload: ActivityUpsertPayload) => Promise<void>
  onClose: () => void
}

function toTimeWithSeconds(value: string): string {
  const trimmed = value.trim()
  return trimmed.length === 5 ? `${trimmed}:00` : trimmed
}

export default function ActivityFormDialog({
  mode,
  initialValues,
  onSubmit,
  onClose,
}: ActivityFormDialogProps) {
  const { t } = useI18n()
  const [values, setValues] = useState<ActivityFormValues>(initialValues)
  const [errors, setErrors] = useState<ActivityFormErrors>({})
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState<{
    kind: "conflict" | "generic"
    message?: string
    code: string
  } | null>(null)
  const dialogRef = useRef<HTMLDivElement>(null)
  const openerRef = useRef<HTMLElement | null>(null)
  const isSubmittingRef = useRef(false)

  useEffect(() => {
    isSubmittingRef.current = isSubmitting
  }, [isSubmitting])

  useEffect(() => {
    openerRef.current =
      document.activeElement instanceof HTMLElement ? document.activeElement : null
    dialogRef.current?.focus()

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape" && !isSubmittingRef.current) {
        onClose()
        return
      }
      if (event.key === "Tab") {
        const dialog = dialogRef.current
        if (!dialog) return
        const focusable = Array.from(dialog.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
        if (focusable.length === 0) {
          event.preventDefault()
          dialog.focus()
          return
        }
        const first = focusable[0]
        const last = focusable[focusable.length - 1]
        const active = document.activeElement
        if (event.shiftKey) {
          if (active === first || active === dialog || !dialog.contains(active)) {
            event.preventDefault()
            last.focus()
          }
        } else if (active === last || !dialog.contains(active)) {
          event.preventDefault()
          first.focus()
        }
      }
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => {
      window.removeEventListener("keydown", handleKeyDown)
      openerRef.current?.focus()
    }
  }, [onClose])

  const updateField = <K extends keyof ActivityFormValues>(
    field: K,
    value: ActivityFormValues[K]
  ) => {
    setValues((prev) => ({ ...prev, [field]: value }))
    setErrors((prev) => ({ ...prev, [field]: undefined }))
    setSubmitError(null)
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmittingRef.current) return

    const nextErrors = validateActivityForm(values)
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0) {
      return
    }

    const trimmedCost = values.estimatedCost.trim()
    const payload: ActivityUpsertPayload = {
      title: values.title.trim(),
      startTime: toTimeWithSeconds(values.startTime),
      endTime: toTimeWithSeconds(values.endTime),
      location: values.location.trim() || null,
      estimatedCost: trimmedCost === "" ? 0 : Number(trimmedCost),
      description: values.description.trim() || null,
      notes: values.notes.trim() || null,
    }

    setIsSubmitting(true)
    setSubmitError(null)
    try {
      await onSubmit(payload)
    } catch (error: unknown) {
      if (error instanceof ApiError) {
        if (error.status === 409 || error.code === "ERR-009") {
          setSubmitError({ kind: "conflict", code: error.code })
        } else {
          setSubmitError({ kind: "generic", message: error.message, code: error.code })
        }
      } else {
        setSubmitError({ kind: "generic", code: "ERR-UNKNOWN" })
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const titleId = mode === "create" ? "activity-form-create-title" : "activity-form-edit-title"

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-foreground/40 p-4 backdrop-blur-sm">
      <div
        ref={dialogRef}
        tabIndex={-1}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        className="flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-3xl border border-border bg-card shadow-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-ring"
      >
        <div className="flex items-start justify-between gap-3 border-b border-border p-5">
          <div>
            <h2 id={titleId} className="font-heading text-xl font-semibold">
              {mode === "create"
                ? t("itineraryPlanner.manual.createTitle")
                : t("itineraryPlanner.manual.editTitle")}
            </h2>
            <p className="mt-1 text-sm text-muted-foreground">
              {t("itineraryPlanner.manual.dialogDescription")}
            </p>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            className="min-h-[44px] min-w-[44px]"
            aria-label={t("itineraryPlanner.manual.closeLabel")}
            onClick={onClose}
            disabled={isSubmitting}
          >
            <X aria-hidden="true" className="size-4" />
          </Button>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-4 overflow-y-auto p-5" noValidate>
          {submitError?.kind === "conflict" && (
            <div
              role="alert"
              className="flex items-start gap-2.5 rounded-2xl border border-destructive/50 bg-destructive/10 p-3.5 text-sm text-foreground"
            >
              <AlertTriangle
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0 text-destructive"
              />
              <div className="flex flex-col gap-0.5">
                <p className="font-semibold text-destructive">
                  {t("itineraryPlanner.manual.errors.scheduleConflictTitle")}
                </p>
                <p>{t("itineraryPlanner.manual.errors.scheduleConflictDescription")}</p>
                <p className="text-xs text-muted-foreground tabular-nums">
                  {t("itineraryPlanner.errors.errorCode", { code: submitError.code })}
                </p>
              </div>
            </div>
          )}

          {submitError?.kind === "generic" && (
            <div
              role="alert"
              className="flex items-start gap-2.5 rounded-2xl border border-destructive/50 bg-destructive/10 p-3.5 text-sm text-foreground"
            >
              <AlertTriangle
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0 text-destructive"
              />
              <div className="flex flex-col gap-0.5">
                <p className="font-medium text-destructive">
                  {submitError.message || t("itineraryPlanner.manual.errors.saveFailed")}
                </p>
                <p className="text-xs text-muted-foreground tabular-nums">
                  {t("itineraryPlanner.errors.errorCode", { code: submitError.code })}
                </p>
              </div>
            </div>
          )}

          <div className="flex flex-col gap-1.5">
            <label htmlFor="activity-title-input" className="text-sm font-medium">
              {t("itineraryPlanner.manual.fields.title")}
            </label>
            <Input
              id="activity-title-input"
              value={values.title}
              onChange={(event) => updateField("title", event.target.value)}
              placeholder={t("itineraryPlanner.manual.placeholders.title")}
              maxLength={200}
              disabled={isSubmitting}
              aria-invalid={Boolean(errors.title)}
              aria-describedby={errors.title ? "activity-title-error" : undefined}
              className="min-h-[44px]"
            />
            {errors.title && (
              <p
                id="activity-title-error"
                className="flex items-center gap-1.5 text-xs text-destructive"
              >
                <AlertTriangle aria-hidden="true" className="size-3.5 shrink-0" />
                <span>{t(`itineraryPlanner.manual.errors.${errors.title}`)}</span>
              </p>
            )}
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="flex flex-col gap-1.5">
              <label htmlFor="activity-start-time" className="text-sm font-medium">
                {t("itineraryPlanner.manual.fields.startTime")}
              </label>
              <Input
                id="activity-start-time"
                type="time"
                value={values.startTime}
                onChange={(event) => updateField("startTime", event.target.value)}
                disabled={isSubmitting}
                aria-invalid={Boolean(errors.startTime)}
                aria-describedby={errors.startTime ? "activity-start-error" : undefined}
                className="min-h-[44px] tabular-nums"
              />
              {errors.startTime && (
                <p
                  id="activity-start-error"
                  className="flex items-center gap-1.5 text-xs text-destructive"
                >
                  <AlertTriangle aria-hidden="true" className="size-3.5 shrink-0" />
                  <span>{t(`itineraryPlanner.manual.errors.${errors.startTime}`)}</span>
                </p>
              )}
            </div>

            <div className="flex flex-col gap-1.5">
              <label htmlFor="activity-end-time" className="text-sm font-medium">
                {t("itineraryPlanner.manual.fields.endTime")}
              </label>
              <Input
                id="activity-end-time"
                type="time"
                value={values.endTime}
                onChange={(event) => updateField("endTime", event.target.value)}
                disabled={isSubmitting}
                aria-invalid={Boolean(errors.endTime)}
                aria-describedby={errors.endTime ? "activity-end-error" : undefined}
                className="min-h-[44px] tabular-nums"
              />
              {errors.endTime && (
                <p
                  id="activity-end-error"
                  className="flex items-center gap-1.5 text-xs text-destructive"
                >
                  <AlertTriangle aria-hidden="true" className="size-3.5 shrink-0" />
                  <span>{t(`itineraryPlanner.manual.errors.${errors.endTime}`)}</span>
                </p>
              )}
            </div>
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="activity-location-input" className="text-sm font-medium">
              {t("itineraryPlanner.manual.fields.location")}
            </label>
            <Input
              id="activity-location-input"
              value={values.location}
              onChange={(event) => updateField("location", event.target.value)}
              placeholder={t("itineraryPlanner.manual.placeholders.location")}
              maxLength={255}
              disabled={isSubmitting}
              className="min-h-[44px]"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="activity-cost-input" className="text-sm font-medium">
              {t("itineraryPlanner.manual.fields.estimatedCost")}
            </label>
            <Input
              id="activity-cost-input"
              type="number"
              min="0"
              step="1000"
              inputMode="decimal"
              value={values.estimatedCost}
              onChange={(event) => updateField("estimatedCost", event.target.value)}
              disabled={isSubmitting}
              aria-invalid={Boolean(errors.estimatedCost)}
              aria-describedby={errors.estimatedCost ? "activity-cost-error" : undefined}
              className="min-h-[44px] tabular-nums"
            />
            {errors.estimatedCost && (
              <p
                id="activity-cost-error"
                className="flex items-center gap-1.5 text-xs text-destructive"
              >
                <AlertTriangle aria-hidden="true" className="size-3.5 shrink-0" />
                <span>{t(`itineraryPlanner.manual.errors.${errors.estimatedCost}`)}</span>
              </p>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="activity-description-input" className="text-sm font-medium">
              {t("itineraryPlanner.manual.fields.description")}
            </label>
            <textarea
              id="activity-description-input"
              value={values.description}
              onChange={(event) => updateField("description", event.target.value)}
              placeholder={t("itineraryPlanner.manual.placeholders.description")}
              maxLength={2000}
              rows={2}
              disabled={isSubmitting}
              className="rounded-xl border border-input bg-background px-3 py-2 text-sm focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="activity-notes-input" className="text-sm font-medium">
              {t("itineraryPlanner.manual.fields.notes")}
            </label>
            <Input
              id="activity-notes-input"
              value={values.notes}
              onChange={(event) => updateField("notes", event.target.value)}
              placeholder={t("itineraryPlanner.manual.placeholders.notes")}
              maxLength={2000}
              disabled={isSubmitting}
              className="min-h-[44px]"
            />
          </div>

          <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
            <Button
              type="button"
              variant="outline"
              className="min-h-[44px]"
              onClick={onClose}
              disabled={isSubmitting}
            >
              {t("itineraryPlanner.manual.cancel")}
            </Button>
            <Button type="submit" className="min-h-[44px]" disabled={isSubmitting}>
              {isSubmitting && (
                <RotateCw
                  aria-hidden="true"
                  className="motion-safe:animate-spin motion-reduce:animate-none"
                />
              )}
              {isSubmitting
                ? t("itineraryPlanner.manual.submitting")
                : mode === "create"
                  ? t("itineraryPlanner.manual.submitCreate")
                  : t("itineraryPlanner.manual.submitUpdate")}
            </Button>
          </div>
        </form>
      </div>
    </div>
  )
}
