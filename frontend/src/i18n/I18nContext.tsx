import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react"

import { I18nContext } from "./context"
import { en } from "./locales/en"
import { vi } from "./locales/vi"
import type {
  Locale,
  TranslationKey,
  TranslationParams,
  TranslationSchema,
} from "./types"

const LOCALE_STORAGE_KEY = "travel_locale"

const DICTIONARIES: Record<Locale, TranslationSchema> = {
  vi,
  en,
}

function readInitialLocale(): Locale {
  try {
    const saved = localStorage.getItem(LOCALE_STORAGE_KEY)
    if (saved === "vi" || saved === "en") {
      return saved
    }
  } catch {
    // Ignore storage access errors in restricted environments
  }
  return "vi"
}

function resolveKey(dictionary: TranslationSchema, key: TranslationKey): string {
  const parts = key.split(".")
  let current: unknown = dictionary

  for (const part of parts) {
    if (typeof current !== "object" || current === null || !(part in current)) {
      return key
    }
    current = (current as Record<string, unknown>)[part]
  }

  return typeof current === "string" ? current : key
}

function interpolate(template: string, params?: TranslationParams): string {
  if (!params) return template
  return template.replace(/\{\{(\w+)\}\}/g, (_, token: string) => {
    const value = params[token]
    return value !== undefined ? String(value) : `{{${token}}}`
  })
}

export function I18nProvider({ children }: { children: ReactNode }) {
  const [locale, setLocaleState] = useState<Locale>(readInitialLocale)

  useEffect(() => {
    document.documentElement.lang = locale
    try {
      localStorage.setItem(LOCALE_STORAGE_KEY, locale)
    } catch {
      // Ignore storage access errors
    }
  }, [locale])

  const setLocale = useCallback((nextLocale: Locale) => {
    setLocaleState(nextLocale)
  }, [])

  const t = useCallback(
    (key: TranslationKey, params?: TranslationParams) => {
      const template = resolveKey(DICTIONARIES[locale], key)
      return interpolate(template, params)
    },
    [locale]
  )

  const value = useMemo(
    () => ({ locale, setLocale, t }),
    [locale, setLocale, t]
  )

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}
