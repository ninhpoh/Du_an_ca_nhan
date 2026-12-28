import type { Locale } from "@/i18n/types"

const INVALID_VALUE_FALLBACK = "—"

export function formatDate(
  value: Date | string | number,
  locale: Locale = "vi"
): string {
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) {
    return INVALID_VALUE_FALLBACK
  }

  return new Intl.DateTimeFormat(locale === "vi" ? "vi-VN" : "en-GB", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(date)
}

export function formatCurrencyVND(
  amount: number,
  locale: Locale = "vi"
): string {
  if (!Number.isFinite(amount)) {
    return INVALID_VALUE_FALLBACK
  }

  return new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US", {
    style: "currency",
    currency: "VND",
    maximumFractionDigits: 0,
  }).format(amount)
}

export function formatNumber(value: number, locale: Locale = "vi"): string {
  if (!Number.isFinite(value)) {
    return INVALID_VALUE_FALLBACK
  }

  return new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US").format(
    value
  )
}
