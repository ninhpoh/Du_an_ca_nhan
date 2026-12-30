import { useId, useMemo, useState, type FormEvent } from "react"
import { AlertCircle, Check, ChevronLeft, ChevronRight, Loader2 } from "lucide-react"
import { useLocation, useSearch } from "wouter"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { useI18n } from "@/i18n/useI18n"
import { formatCurrencyVND } from "@/lib/formatters"
import { cn } from "@/lib/utils"
import { ApiError } from "@/services/api-client"
import { tripApi } from "@/services/trip-api"

type BuilderStep = 1 | 2 | 3
type TripField = "name" | "origin" | "startDate" | "endDate" | "numberOfPeople" | "timezone" | "budget"
type FieldErrors = Partial<Record<TripField, string>>

const INTEREST_OPTIONS = [
  { id: "food", labelKey: "tripBuilder.interests.food" },
  { id: "beach", labelKey: "tripBuilder.interests.beach" },
  { id: "culture", labelKey: "tripBuilder.interests.culture" },
  { id: "adventure", labelKey: "tripBuilder.interests.adventure" },
  { id: "relax", labelKey: "tripBuilder.interests.relax" },
  { id: "shopping", labelKey: "tripBuilder.interests.shopping" },
] as const

const GROUP_PRESETS = [
  { id: "solo", people: 1, labelKey: "tripBuilder.presets.solo" },
  { id: "couple", people: 2, labelKey: "tripBuilder.presets.couple" },
  { id: "group", people: 4, labelKey: "tripBuilder.presets.group" },
] as const

function parseDestinationId(searchString: string): number | null {
  const raw = new URLSearchParams(searchString).get("destinationId")
  if (!raw) {
    return null
  }
  const parsed = Number(raw)
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null
}

function getDefaultTimezone(): string {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || "Asia/Ho_Chi_Minh"
  } catch {
    return "Asia/Ho_Chi_Minh"
  }
}

function stepForField(field: string): BuilderStep {
  if (field === "name" || field === "origin") {
    return 1
  }
  if (field === "startDate" || field === "endDate" || field === "numberOfPeople" || field === "timezone") {
    return 2
  }
  return 3
}

export default function TripBuilderPage() {
  const { locale, t } = useI18n()
  const [, setLocation] = useLocation()
  const searchString = useSearch()

  const destinationId = useMemo(() => parseDestinationId(searchString), [searchString])

  const baseId = useId()
  const nameId = `${baseId}-name`
  const originId = `${baseId}-origin`
  const startDateId = `${baseId}-start-date`
  const endDateId = `${baseId}-end-date`
  const peopleId = `${baseId}-people`
  const timezoneId = `${baseId}-timezone`
  const budgetId = `${baseId}-budget`
  const currencyId = `${baseId}-currency`

  const [step, setStep] = useState<BuilderStep>(1)
  const [name, setName] = useState("")
  const [origin, setOrigin] = useState("")
  const [startDate, setStartDate] = useState("")
  const [endDate, setEndDate] = useState("")
  const [numberOfPeople, setNumberOfPeople] = useState("2")
  const [timezone, setTimezone] = useState(getDefaultTimezone)
  const [budget, setBudget] = useState("10000000")
  const [currency, setCurrency] = useState("VND")
  const [selectedInterests, setSelectedInterests] = useState<string[]>([])
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  const clearFieldError = (field: TripField) => {
    setFieldErrors((prev) => {
      if (!prev[field]) {
        return prev
      }
      const next = { ...prev }
      delete next[field]
      return next
    })
  }

  const validateStep = (targetStep: BuilderStep): FieldErrors => {
    const errors: FieldErrors = {}

    if (targetStep === 1) {
      if (!name.trim()) {
        errors.name = t("tripBuilder.errors.nameRequired")
      }
    }

    if (targetStep === 2) {
      if (!startDate) {
        errors.startDate = t("tripBuilder.errors.startDateRequired")
      }
      if (!endDate) {
        errors.endDate = t("tripBuilder.errors.endDateRequired")
      } else if (startDate && endDate < startDate) {
        errors.endDate = t("tripBuilder.errors.endDateBeforeStart")
      }

      const parsedPeople = Number(numberOfPeople)
      if (!Number.isInteger(parsedPeople) || parsedPeople < 1) {
        errors.numberOfPeople = t("tripBuilder.errors.numberOfPeopleMin")
      }
    }

    if (targetStep === 3) {
      if (!budget.trim()) {
        errors.budget = t("tripBuilder.errors.budgetRequired")
      } else {
        const parsedBudget = Number(budget)
        if (!Number.isFinite(parsedBudget) || parsedBudget <= 0) {
          errors.budget = t("tripBuilder.errors.budgetMin")
        }
      }
    }

    return errors
  }

  const handleNext = () => {
    setFormError(null)
    const errors = validateStep(step)
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors)
      return
    }
    setFieldErrors({})
    setStep((prev) => (prev < 3 ? ((prev + 1) as BuilderStep) : prev))
  }

  const handleBack = () => {
    setFormError(null)
    setFieldErrors({})
    setStep((prev) => (prev > 1 ? ((prev - 1) as BuilderStep) : prev))
  }

  const toggleInterest = (interestId: string) => {
    setSelectedInterests((prev) =>
      prev.includes(interestId)
        ? prev.filter((item) => item !== interestId)
        : [...prev, interestId]
    )
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting) {
      return
    }

    if (step < 3) {
      handleNext()
      return
    }

    setFormError(null)
    const stepErrors = {
      ...validateStep(1),
      ...validateStep(2),
      ...validateStep(3),
    }
    if (Object.keys(stepErrors).length > 0) {
      setFieldErrors(stepErrors)
      const firstErrorField = Object.keys(stepErrors)[0]
      if (firstErrorField) {
        setStep(stepForField(firstErrorField))
      }
      return
    }

    setFieldErrors({})
    setIsSubmitting(true)

    const interestLabels = selectedInterests
      .map((id) => {
        const option = INTEREST_OPTIONS.find((opt) => opt.id === id)
        return option ? t(option.labelKey) : id
      })
      .join(", ")

    try {
      const created = await tripApi.createTrip({
        name: name.trim(),
        destinationId,
        origin: origin.trim() || null,
        startDate,
        endDate,
        budget: Number(budget),
        currency,
        numberOfPeople: Number(numberOfPeople),
        travelStyle: interestLabels ? interestLabels.slice(0, 100) : null,
        timezone: timezone.trim() || null,
      })
      setLocation(`/trips/${created.id}`)
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.details.length > 0) {
          const mapped: FieldErrors = {}
          let firstStep: BuilderStep | null = null
          for (const issue of error.details) {
            if (
              issue.field === "name" ||
              issue.field === "origin" ||
              issue.field === "startDate" ||
              issue.field === "endDate" ||
              issue.field === "numberOfPeople" ||
              issue.field === "timezone" ||
              issue.field === "budget"
            ) {
              mapped[issue.field] = issue.issue
              if (firstStep === null) {
                firstStep = stepForField(issue.field)
              }
            }
          }
          if (Object.keys(mapped).length > 0) {
            setFieldErrors(mapped)
            if (firstStep !== null) {
              setStep(firstStep)
            }
            return
          }
        }
        setFormError(error.message || t("tripBuilder.errors.generic"))
      } else {
        setFormError(t("tripBuilder.errors.generic"))
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const parsedBudgetValue = Number(budget)
  const showBudgetPreview =
    currency === "VND" && Number.isFinite(parsedBudgetValue) && parsedBudgetValue > 0

  const stepsMeta = [
    { num: 1 as const, label: t("tripBuilder.steps.basics") },
    { num: 2 as const, label: t("tripBuilder.steps.schedule") },
    { num: 3 as const, label: t("tripBuilder.steps.budget") },
  ]

  return (
    <div className="mx-auto flex w-full max-w-2xl flex-col gap-6">
      <div className="flex flex-col gap-1">
        <p className="text-xs font-medium tracking-wide text-muted-foreground uppercase">
          {t("tripBuilder.stepIndicator", { current: step, total: 3 })}
        </p>
        <h1 className="font-heading text-3xl font-semibold">{t("pages.newTripTitle")}</h1>
        <p className="text-sm text-muted-foreground">{t("pages.newTripSubtitle")}</p>
      </div>

      <nav aria-label={t("tripBuilder.stepperLabel")}>
        <ol className="grid grid-cols-3 gap-2">
          {stepsMeta.map(({ num, label }) => {
            const isCurrent = step === num
            const isCompleted = step > num

            return (
              <li
                key={num}
                aria-current={isCurrent ? "step" : undefined}
                className={cn(
                  "flex items-center gap-2 rounded-2xl border px-3 py-2.5 text-xs font-medium transition-colors motion-reduce:transition-none sm:text-sm",
                  isCurrent && "border-primary bg-primary text-primary-foreground",
                  isCompleted && "border-secondary bg-secondary text-secondary-foreground",
                  !isCurrent && !isCompleted && "border-border bg-card text-muted-foreground"
                )}
              >
                <span className="flex size-6 shrink-0 items-center justify-center rounded-full border border-current/30 text-xs font-semibold">
                  {isCompleted ? <Check aria-hidden="true" className="size-3.5" /> : num}
                </span>
                <span className="truncate">{label}</span>
              </li>
            )
          })}
        </ol>
      </nav>

      <Card className="rounded-3xl border-border bg-card shadow-sm">
        <CardHeader>
          <CardTitle className="font-heading text-xl">
            {stepsMeta.find((s) => s.num === step)?.label}
          </CardTitle>
          {destinationId !== null && (
            <CardDescription>
              <Badge variant="secondary">
                {t("tripBuilder.prefilledDestination", { id: destinationId })}
              </Badge>
            </CardDescription>
          )}
        </CardHeader>

        <CardContent>
          {formError && (
            <div
              role="alert"
              className="mb-4 flex items-start gap-2.5 rounded-xl border border-destructive/40 bg-destructive/10 px-3.5 py-2.5 text-sm text-destructive"
            >
              <AlertCircle aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
              <span>{formError}</span>
            </div>
          )}

          <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-5">
            {step === 1 && (
              <>
                <div className="flex flex-col gap-1.5">
                  <label htmlFor={nameId} className="text-sm font-medium text-foreground">
                    {t("tripBuilder.nameLabel")}
                  </label>
                  <Input
                    id={nameId}
                    name="name"
                    type="text"
                    placeholder={t("tripBuilder.namePlaceholder")}
                    value={name}
                    disabled={isSubmitting}
                    aria-invalid={Boolean(fieldErrors.name)}
                    aria-describedby={fieldErrors.name ? `${nameId}-error` : undefined}
                    onChange={(e) => {
                      setName(e.target.value)
                      clearFieldError("name")
                    }}
                    className="h-11"
                  />
                  {fieldErrors.name && (
                    <p
                      id={`${nameId}-error`}
                      role="alert"
                      className="flex items-center gap-1.5 text-xs text-destructive"
                    >
                      <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                      <span>{fieldErrors.name}</span>
                    </p>
                  )}
                </div>

                <div className="flex flex-col gap-1.5">
                  <label htmlFor={originId} className="text-sm font-medium text-foreground">
                    {t("tripBuilder.originLabel")}
                  </label>
                  <Input
                    id={originId}
                    name="origin"
                    type="text"
                    placeholder={t("tripBuilder.originPlaceholder")}
                    value={origin}
                    disabled={isSubmitting}
                    aria-invalid={Boolean(fieldErrors.origin)}
                    aria-describedby={fieldErrors.origin ? `${originId}-error` : undefined}
                    onChange={(e) => {
                      setOrigin(e.target.value)
                      clearFieldError("origin")
                    }}
                    className="h-11"
                  />
                  {fieldErrors.origin && (
                    <p
                      id={`${originId}-error`}
                      role="alert"
                      className="flex items-center gap-1.5 text-xs text-destructive"
                    >
                      <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                      <span>{fieldErrors.origin}</span>
                    </p>
                  )}
                </div>
              </>
            )}

            {step === 2 && (
              <>
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="flex flex-col gap-1.5">
                    <label htmlFor={startDateId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.startDateLabel")}
                    </label>
                    <Input
                      id={startDateId}
                      name="startDate"
                      type="date"
                      value={startDate}
                      disabled={isSubmitting}
                      aria-invalid={Boolean(fieldErrors.startDate)}
                      aria-describedby={fieldErrors.startDate ? `${startDateId}-error` : undefined}
                      onChange={(e) => {
                        setStartDate(e.target.value)
                        clearFieldError("startDate")
                        clearFieldError("endDate")
                      }}
                      className="h-11"
                    />
                    {fieldErrors.startDate && (
                      <p
                        id={`${startDateId}-error`}
                        role="alert"
                        className="flex items-center gap-1.5 text-xs text-destructive"
                      >
                        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                        <span>{fieldErrors.startDate}</span>
                      </p>
                    )}
                  </div>

                  <div className="flex flex-col gap-1.5">
                    <label htmlFor={endDateId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.endDateLabel")}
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
                      onChange={(e) => {
                        setEndDate(e.target.value)
                        clearFieldError("endDate")
                      }}
                      className="h-11"
                    />
                    {fieldErrors.endDate && (
                      <p
                        id={`${endDateId}-error`}
                        role="alert"
                        className="flex items-center gap-1.5 text-xs text-destructive"
                      >
                        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                        <span>{fieldErrors.endDate}</span>
                      </p>
                    )}
                  </div>
                </div>

                <div className="flex flex-col gap-2">
                  <span className="text-sm font-medium text-foreground">
                    {t("tripBuilder.groupPresetLabel")}
                  </span>
                  <div className="flex flex-wrap gap-2">
                    {GROUP_PRESETS.map((preset) => {
                      const active = Number(numberOfPeople) === preset.people
                      return (
                        <button
                          key={preset.id}
                          type="button"
                          aria-pressed={active}
                          disabled={isSubmitting}
                          onClick={() => {
                            setNumberOfPeople(String(preset.people))
                            clearFieldError("numberOfPeople")
                          }}
                          className={cn(
                            "inline-flex min-h-[44px] items-center gap-1.5 rounded-xl border px-3.5 py-2 text-sm font-medium transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring",
                            active
                              ? "border-primary bg-secondary text-secondary-foreground"
                              : "border-border bg-background text-foreground hover:bg-secondary/50"
                          )}
                        >
                          {active && <Check aria-hidden="true" className="size-4 shrink-0" />}
                          <span>{t(preset.labelKey)}</span>
                        </button>
                      )
                    })}
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                  <div className="flex flex-col gap-1.5">
                    <label htmlFor={peopleId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.numberOfPeopleLabel")}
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
                      aria-describedby={fieldErrors.numberOfPeople ? `${peopleId}-error` : undefined}
                      onChange={(e) => {
                        setNumberOfPeople(e.target.value)
                        clearFieldError("numberOfPeople")
                      }}
                      className="h-11 tabular-nums"
                    />
                    {fieldErrors.numberOfPeople && (
                      <p
                        id={`${peopleId}-error`}
                        role="alert"
                        className="flex items-center gap-1.5 text-xs text-destructive"
                      >
                        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                        <span>{fieldErrors.numberOfPeople}</span>
                      </p>
                    )}
                  </div>

                  <div className="flex flex-col gap-1.5">
                    <label htmlFor={timezoneId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.timezoneLabel")}
                    </label>
                    <Input
                      id={timezoneId}
                      name="timezone"
                      type="text"
                      value={timezone}
                      disabled={isSubmitting}
                      aria-invalid={Boolean(fieldErrors.timezone)}
                      aria-describedby={fieldErrors.timezone ? `${timezoneId}-error` : undefined}
                      onChange={(e) => {
                        setTimezone(e.target.value)
                        clearFieldError("timezone")
                      }}
                      className="h-11"
                    />
                    {fieldErrors.timezone && (
                      <p
                        id={`${timezoneId}-error`}
                        role="alert"
                        className="flex items-center gap-1.5 text-xs text-destructive"
                      >
                        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                        <span>{fieldErrors.timezone}</span>
                      </p>
                    )}
                  </div>
                </div>
              </>
            )}

            {step === 3 && (
              <>
                <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                  <div className="flex flex-col gap-1.5 sm:col-span-2">
                    <label htmlFor={budgetId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.budgetLabel")}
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
                      onChange={(e) => {
                        setBudget(e.target.value)
                        clearFieldError("budget")
                      }}
                      className="h-11 tabular-nums"
                    />
                    {showBudgetPreview && (
                      <p className="text-xs text-muted-foreground tabular-nums">
                        {t("tripBuilder.budgetPreview", {
                          amount: formatCurrencyVND(parsedBudgetValue, locale),
                        })}
                      </p>
                    )}
                    {fieldErrors.budget && (
                      <p
                        id={`${budgetId}-error`}
                        role="alert"
                        className="flex items-center gap-1.5 text-xs text-destructive"
                      >
                        <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                        <span>{fieldErrors.budget}</span>
                      </p>
                    )}
                  </div>

                  <div className="flex flex-col gap-1.5">
                    <label htmlFor={currencyId} className="text-sm font-medium text-foreground">
                      {t("tripBuilder.currencyLabel")}
                    </label>
                    <select
                      id={currencyId}
                      name="currency"
                      value={currency}
                      disabled={isSubmitting}
                      onChange={(e) => setCurrency(e.target.value)}
                      className="h-11 rounded-md border border-input bg-transparent px-3 text-sm shadow-xs outline-none focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50"
                    >
                      <option value="VND">VND</option>
                      <option value="USD">USD</option>
                    </select>
                  </div>
                </div>

                <div className="flex flex-col gap-2">
                  <div>
                    <span className="text-sm font-medium text-foreground">
                      {t("tripBuilder.interestsLabel")}
                    </span>
                    <p className="text-xs text-muted-foreground">
                      {t("tripBuilder.interestsHint")}
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {INTEREST_OPTIONS.map((option) => {
                      const selected = selectedInterests.includes(option.id)
                      return (
                        <button
                          key={option.id}
                          type="button"
                          aria-pressed={selected}
                          disabled={isSubmitting}
                          onClick={() => toggleInterest(option.id)}
                          className={cn(
                            "inline-flex min-h-[44px] items-center gap-1.5 rounded-xl border px-3.5 py-2 text-sm font-medium transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring",
                            selected
                              ? "border-primary bg-secondary text-secondary-foreground"
                              : "border-border bg-background text-foreground hover:bg-secondary/50"
                          )}
                        >
                          {selected && <Check aria-hidden="true" className="size-4 shrink-0" />}
                          <span>{t(option.labelKey)}</span>
                        </button>
                      )
                    })}
                  </div>
                </div>
              </>
            )}

            <div className="flex items-center justify-between gap-3 border-t border-border pt-4">
              {step > 1 ? (
                <Button
                  type="button"
                  variant="outline"
                  disabled={isSubmitting}
                  onClick={handleBack}
                  className="min-h-[44px]"
                >
                  <ChevronLeft aria-hidden="true" className="size-4" />
                  <span>{t("tripBuilder.backButton")}</span>
                </Button>
              ) : (
                <span />
              )}

              {step < 3 ? (
                <Button type="button" onClick={handleNext} className="min-h-[44px]">
                  <span>{t("tripBuilder.nextButton")}</span>
                  <ChevronRight aria-hidden="true" className="size-4" />
                </Button>
              ) : (
                <Button type="submit" disabled={isSubmitting} className="min-h-[44px]">
                  {isSubmitting && (
                    <Loader2
                      aria-hidden="true"
                      className="size-4 animate-spin motion-reduce:animate-none"
                    />
                  )}
                  <span>
                    {isSubmitting
                      ? t("tripBuilder.submittingButton")
                      : t("tripBuilder.submitButton")}
                  </span>
                </Button>
              )}
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
