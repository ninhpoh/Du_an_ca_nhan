import { useEffect, useId, useRef, useState, type FormEvent } from "react"
import { AlertCircle, CheckCircle2, Eye, EyeOff, Loader2, Plane } from "lucide-react"
import { Link, useLocation, useSearch } from "wouter"

import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { useAuth } from "@/contexts/auth-context"
import { useI18n } from "@/i18n/useI18n"
import { ApiError } from "@/services/api-client"
import { authApi } from "@/services/auth-api"

type RegisterField = "fullName" | "email" | "password" | "confirmPassword"
type FieldErrors = Partial<Record<RegisterField, string>>

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function resolveSafeRedirect(searchString: string): string {
  const params = new URLSearchParams(searchString)
  const redirect = params.get("redirect")
  if (redirect && redirect.startsWith("/") && !redirect.startsWith("//")) {
    return redirect
  }
  return "/dashboard"
}

export default function RegisterPage() {
  const { locale, setLocale, t } = useI18n()
  const { setSession } = useAuth()
  const [, setLocation] = useLocation()
  const searchString = useSearch()

  const baseId = useId()
  const fullNameId = `${baseId}-full-name`
  const emailId = `${baseId}-email`
  const passwordId = `${baseId}-password`
  const passwordHintId = `${baseId}-password-hint`
  const confirmPasswordId = `${baseId}-confirm-password`

  const [fullName, setFullName] = useState("")
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [confirmPassword, setConfirmPassword] = useState("")
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [isSuccess, setIsSuccess] = useState(false)
  const redirectTimerRef = useRef<number | null>(null)

  useEffect(() => {
    return () => {
      if (redirectTimerRef.current !== null) {
        window.clearTimeout(redirectTimerRef.current)
      }
    }
  }, [])

  const clearFieldError = (field: RegisterField) => {
    setFieldErrors((prev) => {
      if (!prev[field]) {
        return prev
      }
      const next = { ...prev }
      delete next[field]
      return next
    })
  }

  const validateClient = (): FieldErrors => {
    const errors: FieldErrors = {}
    const trimmedName = fullName.trim()
    const trimmedEmail = email.trim()

    if (!trimmedName) {
      errors.fullName = t("auth.register.errors.fullNameRequired")
    } else if (trimmedName.length < 2) {
      errors.fullName = t("auth.register.errors.fullNameMin")
    }

    if (!trimmedEmail) {
      errors.email = t("auth.register.errors.emailRequired")
    } else if (!EMAIL_PATTERN.test(trimmedEmail)) {
      errors.email = t("auth.register.errors.emailInvalid")
    }

    if (!password) {
      errors.password = t("auth.register.errors.passwordRequired")
    } else if (password.length < 8) {
      errors.password = t("auth.register.errors.passwordMin")
    }

    if (!confirmPassword) {
      errors.confirmPassword = t("auth.register.errors.confirmPasswordRequired")
    } else if (confirmPassword !== password) {
      errors.confirmPassword = t("auth.register.errors.confirmPasswordMismatch")
    }

    return errors
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (isSubmitting || isSuccess) {
      return
    }

    setFormError(null)
    const clientErrors = validateClient()
    if (Object.keys(clientErrors).length > 0) {
      setFieldErrors(clientErrors)
      return
    }

    setFieldErrors({})
    setIsSubmitting(true)

    try {
      const response = await authApi.register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
      })
      setSession(response.accessToken, response.refreshToken)
      setIsSuccess(true)
      const target = resolveSafeRedirect(searchString)
      redirectTimerRef.current = window.setTimeout(() => {
        setLocation(target)
      }, 300)
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.status === 409) {
          setFieldErrors({ email: t("auth.register.errors.emailExists") })
          return
        }

        if (error.details.length > 0) {
          const mapped: FieldErrors = {}
          for (const issue of error.details) {
            if (
              issue.field === "fullName" ||
              issue.field === "email" ||
              issue.field === "password"
            ) {
              mapped[issue.field] = issue.issue
            }
          }
          if (Object.keys(mapped).length > 0) {
            setFieldErrors(mapped)
            return
          }
        }

        setFormError(error.message || t("auth.register.errors.generic"))
      } else {
        setFormError(t("auth.register.errors.generic"))
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  const isBusy = isSubmitting || isSuccess

  return (
    <div className="flex min-h-screen flex-col bg-background text-foreground">
      <header className="mx-auto flex w-full max-w-5xl items-center justify-between gap-4 px-4 py-5 sm:px-6">
        <Link
          href="/"
          className="flex items-center gap-2 font-heading text-lg font-semibold focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          <Plane aria-hidden="true" className="size-5 text-accent" />
          <span>{t("common.appName")}</span>
        </Link>
        <Button
          type="button"
          variant="outline"
          size="sm"
          className="min-h-[44px] min-w-[44px]"
          aria-label={t("common.switchLanguageLabel", {
            lang: locale === "vi" ? "EN" : "VI",
          })}
          onClick={() => setLocale(locale === "vi" ? "en" : "vi")}
        >
          {locale === "vi" ? t("common.switchToEn") : t("common.switchToVi")}
        </Button>
      </header>

      <main className="flex flex-1 items-center justify-center px-4 py-8">
        <Card className="w-full max-w-md rounded-3xl border-border bg-card shadow-sm">
          <CardHeader className="space-y-1.5">
            <CardTitle className="font-heading text-2xl">
              {t("auth.registerTitle")}
            </CardTitle>
            <CardDescription>{t("auth.registerSubtitle")}</CardDescription>
          </CardHeader>

          <CardContent className="flex flex-col gap-5">
            {formError && (
              <div
                role="alert"
                className="flex items-start gap-2.5 rounded-xl border border-destructive/40 bg-destructive/10 px-3.5 py-2.5 text-sm text-destructive"
              >
                <AlertCircle aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                <span>{formError}</span>
              </div>
            )}

            {isSuccess && (
              <div
                role="status"
                className="flex items-start gap-2.5 rounded-xl border border-success/40 bg-success/10 px-3.5 py-2.5 text-sm text-success"
              >
                <CheckCircle2 aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                <span>{t("auth.register.successMessage")}</span>
              </div>
            )}

            <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-4">
              <div className="flex flex-col gap-1.5">
                <label htmlFor={fullNameId} className="text-sm font-medium text-foreground">
                  {t("auth.register.fullNameLabel")}
                </label>
                <Input
                  id={fullNameId}
                  name="fullName"
                  type="text"
                  autoComplete="name"
                  placeholder={t("auth.register.fullNamePlaceholder")}
                  value={fullName}
                  disabled={isBusy}
                  aria-invalid={Boolean(fieldErrors.fullName)}
                  aria-describedby={fieldErrors.fullName ? `${fullNameId}-error` : undefined}
                  onChange={(e) => {
                    setFullName(e.target.value)
                    clearFieldError("fullName")
                  }}
                  className="h-11"
                />
                {fieldErrors.fullName && (
                  <p
                    id={`${fullNameId}-error`}
                    role="alert"
                    className="flex items-center gap-1.5 text-xs text-destructive"
                  >
                    <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                    <span>{fieldErrors.fullName}</span>
                  </p>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <label htmlFor={emailId} className="text-sm font-medium text-foreground">
                  {t("auth.register.emailLabel")}
                </label>
                <Input
                  id={emailId}
                  name="email"
                  type="email"
                  autoComplete="email"
                  placeholder={t("auth.register.emailPlaceholder")}
                  value={email}
                  disabled={isBusy}
                  aria-invalid={Boolean(fieldErrors.email)}
                  aria-describedby={fieldErrors.email ? `${emailId}-error` : undefined}
                  onChange={(e) => {
                    setEmail(e.target.value)
                    clearFieldError("email")
                  }}
                  className="h-11"
                />
                {fieldErrors.email && (
                  <p
                    id={`${emailId}-error`}
                    role="alert"
                    className="flex items-center gap-1.5 text-xs text-destructive"
                  >
                    <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                    <span>{fieldErrors.email}</span>
                  </p>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <label htmlFor={passwordId} className="text-sm font-medium text-foreground">
                  {t("auth.register.passwordLabel")}
                </label>
                <div className="relative">
                  <Input
                    id={passwordId}
                    name="password"
                    type={showPassword ? "text" : "password"}
                    autoComplete="new-password"
                    value={password}
                    disabled={isBusy}
                    aria-invalid={Boolean(fieldErrors.password)}
                    aria-describedby={
                      fieldErrors.password
                        ? `${passwordHintId} ${passwordId}-error`
                        : passwordHintId
                    }
                    onChange={(e) => {
                      setPassword(e.target.value)
                      clearFieldError("password")
                    }}
                    className="h-11 pr-12"
                  />
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    disabled={isBusy}
                    aria-label={
                      showPassword
                        ? t("auth.register.hidePassword")
                        : t("auth.register.showPassword")
                    }
                    aria-pressed={showPassword}
                    onClick={() => setShowPassword((prev) => !prev)}
                    className="absolute top-0 right-0 h-11 w-11 text-muted-foreground hover:text-foreground"
                  >
                    {showPassword ? (
                      <EyeOff aria-hidden="true" className="size-4" />
                    ) : (
                      <Eye aria-hidden="true" className="size-4" />
                    )}
                  </Button>
                </div>
                <p id={passwordHintId} className="text-xs text-muted-foreground">
                  {t("auth.register.passwordHint")}
                </p>
                {fieldErrors.password && (
                  <p
                    id={`${passwordId}-error`}
                    role="alert"
                    className="flex items-center gap-1.5 text-xs text-destructive"
                  >
                    <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                    <span>{fieldErrors.password}</span>
                  </p>
                )}
              </div>

              <div className="flex flex-col gap-1.5">
                <label
                  htmlFor={confirmPasswordId}
                  className="text-sm font-medium text-foreground"
                >
                  {t("auth.register.confirmPasswordLabel")}
                </label>
                <div className="relative">
                  <Input
                    id={confirmPasswordId}
                    name="confirmPassword"
                    type={showConfirmPassword ? "text" : "password"}
                    autoComplete="new-password"
                    value={confirmPassword}
                    disabled={isBusy}
                    aria-invalid={Boolean(fieldErrors.confirmPassword)}
                    aria-describedby={
                      fieldErrors.confirmPassword
                        ? `${confirmPasswordId}-error`
                        : undefined
                    }
                    onChange={(e) => {
                      setConfirmPassword(e.target.value)
                      clearFieldError("confirmPassword")
                    }}
                    className="h-11 pr-12"
                  />
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    disabled={isBusy}
                    aria-label={
                      showConfirmPassword
                        ? t("auth.register.hidePassword")
                        : t("auth.register.showPassword")
                    }
                    aria-pressed={showConfirmPassword}
                    onClick={() => setShowConfirmPassword((prev) => !prev)}
                    className="absolute top-0 right-0 h-11 w-11 text-muted-foreground hover:text-foreground"
                  >
                    {showConfirmPassword ? (
                      <EyeOff aria-hidden="true" className="size-4" />
                    ) : (
                      <Eye aria-hidden="true" className="size-4" />
                    )}
                  </Button>
                </div>
                {fieldErrors.confirmPassword && (
                  <p
                    id={`${confirmPasswordId}-error`}
                    role="alert"
                    className="flex items-center gap-1.5 text-xs text-destructive"
                  >
                    <AlertCircle aria-hidden="true" className="size-3.5 shrink-0" />
                    <span>{fieldErrors.confirmPassword}</span>
                  </p>
                )}
              </div>

              <Button
                type="submit"
                disabled={isBusy}
                className="mt-1 min-h-[44px] w-full"
              >
                {isSubmitting && (
                  <Loader2
                    aria-hidden="true"
                    className="size-4 animate-spin motion-reduce:animate-none"
                  />
                )}
                <span>
                  {isSubmitting
                    ? t("auth.register.submittingButton")
                    : t("auth.register.submitButton")}
                </span>
              </Button>
            </form>

            <div className="flex items-center justify-between text-sm">
              <Link
                href="/login"
                className="text-primary underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              >
                {t("auth.goToLogin")}
              </Link>
              <Link
                href="/"
                className="text-muted-foreground underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              >
                {t("common.backHome")}
              </Link>
            </div>
          </CardContent>
        </Card>
      </main>
    </div>
  )
}
