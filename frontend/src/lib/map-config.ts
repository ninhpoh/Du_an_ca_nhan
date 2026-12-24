export const DEFAULT_MAP_STYLE = "alidade_smooth"

const configuredStyle = import.meta.env.VITE_MAP_STYLE?.trim()

export const MAP_STYLE = configuredStyle || DEFAULT_MAP_STYLE

export const TILE_URL = `https://tiles.stadiamaps.com/tiles/${MAP_STYLE}/{z}/{x}/{y}{r}.png`

export const TILE_ATTRIBUTION =
  '&copy; <a href="https://stadiamaps.com/" target="_blank" rel="noopener noreferrer">Stadia Maps</a>, &copy; <a href="https://openmaptiles.org/" target="_blank" rel="noopener noreferrer">OpenMapTiles</a>, &copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap</a> contributors'

export const MAX_ZOOM = 20

/** Tâm mặc định: Đà Nẵng, Việt Nam */
export const DEFAULT_CENTER: [number, number] = [16.0544, 108.2022]

export const DEFAULT_ZOOM = 13
