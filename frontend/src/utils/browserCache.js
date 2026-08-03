const CACHE_PREFIX = 'rice_trade_cache:'
export const ONE_DAY_MS = 24 * 60 * 60 * 1000

export function getBrowserCache(key) {
  try {
    const raw = localStorage.getItem(`${CACHE_PREFIX}${key}`)
    if (!raw) return undefined

    const entry = JSON.parse(raw)
    if (!entry || entry.expiresAt <= Date.now()) {
      localStorage.removeItem(`${CACHE_PREFIX}${key}`)
      return undefined
    }
    return entry.value
  } catch {
    return undefined
  }
}

export function setBrowserCache(key, value, ttl = ONE_DAY_MS) {
  try {
    localStorage.setItem(`${CACHE_PREFIX}${key}`, JSON.stringify({
      value,
      expiresAt: Date.now() + ttl
    }))
  } catch {
    // Storage can be unavailable or full; the in-memory value remains usable.
  }
}
