import assert from "node:assert/strict"
import { describe, it } from "node:test"

import {
  extractUserNotes,
  validateActivityForm,
  type ActivityFormValues,
} from "../src/lib/activity-form-utils.ts"

const VALID_VALUES: ActivityFormValues = {
  title: "Tham quan Bảo tàng Chăm",
  startTime: "09:00",
  endTime: "10:30",
  location: "Số 02 Đường 2/9",
  estimatedCost: "120000",
  description: "Xem điêu khắc Chăm",
  notes: "Mang nước",
}

describe("validateActivityForm", () => {
  it("accepts valid values including empty or zero estimated cost", () => {
    assert.deepEqual(validateActivityForm(VALID_VALUES), {})
    assert.deepEqual(validateActivityForm({ ...VALID_VALUES, estimatedCost: "" }), {})
    assert.deepEqual(validateActivityForm({ ...VALID_VALUES, estimatedCost: "0" }), {})
  })

  it("rejects blank title and title longer than 200 characters", () => {
    assert.equal(validateActivityForm({ ...VALID_VALUES, title: "   " }).title, "titleRequired")
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, title: "a".repeat(201) }).title,
      "titleMax"
    )
    assert.equal(validateActivityForm({ ...VALID_VALUES, title: "a".repeat(200) }).title, undefined)
  })

  it("rejects missing start/end time and endTime <= startTime (BR-005)", () => {
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, startTime: "" }).startTime,
      "startTimeRequired"
    )
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, endTime: "" }).endTime,
      "endTimeRequired"
    )
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, startTime: "10:00", endTime: "10:00" }).endTime,
      "endTimeBeforeStart"
    )
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, startTime: "11:00", endTime: "10:00" }).endTime,
      "endTimeBeforeStart"
    )
  })

  it("rejects negative or non-numeric estimated cost", () => {
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, estimatedCost: "-1" }).estimatedCost,
      "costInvalid"
    )
    assert.equal(
      validateActivityForm({ ...VALID_VALUES, estimatedCost: "abc" }).estimatedCost,
      "costInvalid"
    )
  })
})

describe("extractUserNotes", () => {
  it("extracts notes after pipe delimiter when prefixed with location label", () => {
    assert.equal(extractUserNotes("Địa điểm: Cầu Rồng | Xem phun lửa 21h"), "Xem phun lửa 21h")
    assert.equal(extractUserNotes("Địa điểm: Cầu Rồng"), "")
    assert.equal(extractUserNotes("Ghi chú riêng"), "Ghi chú riêng")
    assert.equal(extractUserNotes("   "), "")
    assert.equal(extractUserNotes(null), "")
    assert.equal(extractUserNotes(undefined), "")
  })
})
