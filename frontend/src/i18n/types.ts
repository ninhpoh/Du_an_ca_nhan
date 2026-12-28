import type { vi } from "./locales/vi"

export type Locale = "vi" | "en"

type DeepStringify<T> = {
  [K in keyof T]: T[K] extends string ? string : DeepStringify<T[K]>
}

export type TranslationSchema = DeepStringify<typeof vi>

type Join<K, P> = K extends string
  ? P extends string
    ? `${K}.${P}`
    : never
  : never

type Leaves<T> = {
  [K in keyof T]: T[K] extends string ? K : Join<K, Leaves<T[K]>>
}[keyof T]

export type TranslationKey = Leaves<TranslationSchema>

export type TranslationParams = Record<string, string | number>
