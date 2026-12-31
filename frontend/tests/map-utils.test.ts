import assert from "node:assert/strict"
import { describe, it } from "node:test"

import {
  buildDayMapPoints,
  filterValidMapPoints,
  INITIAL_TILE_ERROR_STATE,
  isValidCoordinatePair,
  TILE_ERROR_THRESHOLD,
  tileErrorReducer,
  type MapActivitySource,
  type MapPoint,
} from "../src/lib/map-utils.ts"

describe("isValidCoordinatePair", () => {
  it("accepts valid finite coordinates including boundaries", () => {
    assert.equal(isValidCoordinatePair(16.0678, 108.2208), true)
    assert.equal(isValidCoordinatePair(-90, -180), true)
    assert.equal(isValidCoordinatePair(90, 180), true)
    assert.equal(isValidCoordinatePair(0, 0), true)
  })

  it("rejects null, undefined, NaN, and Infinity values", () => {
    assert.equal(isValidCoordinatePair(null, 108.2208), false)
    assert.equal(isValidCoordinatePair(16.0678, null), false)
    assert.equal(isValidCoordinatePair(undefined, undefined), false)
    assert.equal(isValidCoordinatePair(Number.NaN, 108.2208), false)
    assert.equal(isValidCoordinatePair(16.0678, Number.POSITIVE_INFINITY), false)
    assert.equal(isValidCoordinatePair(Number.NEGATIVE_INFINITY, 108.2208), false)
  })

  it("rejects out-of-range latitude and longitude values", () => {
    assert.equal(isValidCoordinatePair(90.1, 108), false)
    assert.equal(isValidCoordinatePair(-90.1, 108), false)
    assert.equal(isValidCoordinatePair(16, 180.1), false)
    assert.equal(isValidCoordinatePair(16, -180.1), false)
  })
})

describe("filterValidMapPoints", () => {
  it("keeps only points with valid coordinates and preserves metadata", () => {
    const points: MapPoint[] = [
      {
        id: "p1",
        lat: 16.0678,
        lng: 108.2208,
        label: "Quán Bà Mua",
        order: 1,
        subtitle: "08:00 · Ăn sáng",
        isVerified: true,
      },
      { id: "p2", lat: null, lng: 108.22, label: "Missing lat", order: 2 },
      { id: "p3", lat: 95, lng: 108.22, label: "Out of range", order: 3 },
      {
        id: "p4",
        lat: 16.0596,
        lng: 108.2468,
        label: "Biển Mỹ Khê",
        order: 4,
        isVerified: false,
      },
    ]

    const result = filterValidMapPoints(points)
    assert.equal(result.length, 2)
    assert.deepEqual(result[0], points[0])
    assert.deepEqual(result[1], points[3])
  })
})

describe("buildDayMapPoints", () => {
  it("excludes invalid coordinates, assigns sequential orders, and preserves verification status", () => {
    const activities: MapActivitySource[] = [
      {
        id: "a1",
        time: "08:00",
        title: "Ăn sáng mì Quảng",
        location: "  Quán Bà Mua  ",
        lat: 16.0678,
        lng: 108.2208,
        isVerified: true,
      },
      {
        id: "a2",
        time: "10:00",
        title: "Nghỉ ngơi tại khách sạn",
        location: "Chưa chốt địa chỉ",
        lat: null,
        lng: null,
      },
      {
        id: "a3",
        time: "12:00",
        title: "Điểm lỗi tọa độ",
        location: "Sai tọa độ",
        lat: 120,
        lng: 108.22,
        isVerified: false,
      },
      {
        id: "a4",
        time: "15:00",
        title: "Quán cà phê mới",
        location: "   ",
        lat: 16.0611,
        lng: 108.2275,
        isVerified: false,
      },
      {
        id: "a5",
        time: "18:00",
        title: "Dạo biển",
        location: "Bãi biển Mỹ Khê",
        lat: 16.0596,
        lng: 108.2468,
      },
    ]

    const result = buildDayMapPoints(activities)

    assert.deepEqual(result, [
      {
        id: "a1",
        lat: 16.0678,
        lng: 108.2208,
        label: "Quán Bà Mua",
        subtitle: "08:00 · Ăn sáng mì Quảng",
        order: 1,
        isVerified: true,
      },
      {
        id: "a4",
        lat: 16.0611,
        lng: 108.2275,
        label: "Quán cà phê mới",
        subtitle: "15:00 · Quán cà phê mới",
        order: 2,
        isVerified: false,
      },
      {
        id: "a5",
        lat: 16.0596,
        lng: 108.2468,
        label: "Bãi biển Mỹ Khê",
        subtitle: "18:00 · Dạo biển",
        order: 3,
        isVerified: undefined,
      },
    ])
  })
})

describe("tileErrorReducer", () => {
  it("uses threshold of 3 consecutive errors before flagging hasError", () => {
    assert.equal(TILE_ERROR_THRESHOLD, 3)

    const s1 = tileErrorReducer(INITIAL_TILE_ERROR_STATE, "tileerror")
    assert.deepEqual(s1, { consecutiveErrors: 1, hasError: false })

    const s2 = tileErrorReducer(s1, "tileerror")
    assert.deepEqual(s2, { consecutiveErrors: 2, hasError: false })

    const s3 = tileErrorReducer(s2, "tileerror")
    assert.deepEqual(s3, { consecutiveErrors: 3, hasError: true })

    const afterLoad = tileErrorReducer(s3, "tileload")
    assert.deepEqual(afterLoad, { consecutiveErrors: 0, hasError: false })

    const afterReset = tileErrorReducer(s3, "reset")
    assert.deepEqual(afterReset, { consecutiveErrors: 0, hasError: false })
  })
})
