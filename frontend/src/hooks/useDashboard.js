import { useEffect, useState } from 'react'
import { getDashboardSummary, getDashboardVersion } from '../api/dashboardApi'

/**
 * Dashboard data store.
 *
 * Lives at module scope, so it survives navigating away from /dashboard and back
 * (React unmounts the page, but this module stays loaded). That is what stops the
 * dashboard from flashing empty every time you switch tabs in the sidebar.
 *
 * Nothing is persisted to localStorage — on a real page refresh the store starts
 * empty and the data is fetched from PostgreSQL again through the Spring Boot API.
 */
const store = {
  data: null,       // last successful DashboardResponse
  version: null,    // fingerprint that produced `data`
  error: null,
  loading: false,   // true only while the very first fetch is in flight
  refreshing: false // true while a background revalidation is in flight
}

const subscribers = new Set()
let summaryInFlight = null
let pollTimer = null

/** How often to ask the server whether anything changed. */
const POLL_INTERVAL_MS = 10000

function emit() {
  const snapshot = { ...store }
  subscribers.forEach((fn) => fn(snapshot))
}

/**
 * Fetch the full summary. Concurrent callers share a single request.
 */
function fetchSummary({ background = false } = {}) {
  if (summaryInFlight) return summaryInFlight

  if (background) {
    store.refreshing = true
  } else {
    store.loading = true
  }
  emit()

  summaryInFlight = getDashboardSummary()
    .then(({ data }) => {
      store.data = data
      store.version = data?.version ?? null
      store.error = null
      return data
    })
    .catch((err) => {
      // Keep whatever data we already have on screen; only surface the error.
      store.error = err?.response?.data?.message || 'Could not load dashboard data'
      return null
    })
    .finally(() => {
      store.loading = false
      store.refreshing = false
      summaryInFlight = null
      emit()
    })

  return summaryInFlight
}

/**
 * Ask the server for the current fingerprint and refetch the summary only if it moved.
 * An idle dashboard therefore costs one very small query per poll.
 */
function revalidate() {
  if (summaryInFlight) return Promise.resolve()

  return getDashboardVersion()
    .then(({ data }) => {
      if (data?.version !== store.version) {
        return fetchSummary({ background: true })
      }
      return null
    })
    .catch(() => null)
}

/** Force a refresh — call after creating/updating employees, attendance, leave or payroll. */
export function refreshDashboard() {
  return fetchSummary({ background: store.data != null })
}

function startPolling() {
  if (pollTimer) return

  pollTimer = setInterval(() => {
    // Don't poll a tab nobody is looking at.
    if (document.visibilityState === 'visible') revalidate()
  }, POLL_INTERVAL_MS)

  window.addEventListener('focus', revalidate)
  document.addEventListener('visibilitychange', onVisibilityChange)
}

function stopPolling() {
  clearInterval(pollTimer)
  pollTimer = null
  window.removeEventListener('focus', revalidate)
  document.removeEventListener('visibilitychange', onVisibilityChange)
}

function onVisibilityChange() {
  if (document.visibilityState === 'visible') revalidate()
}

/**
 * Subscribe a component to the dashboard store.
 * Returns the current snapshot plus a manual `refresh`.
 */
export function useDashboard() {
  const [state, setState] = useState(() => ({ ...store }))

  useEffect(() => {
    subscribers.add(setState)
    setState({ ...store })

    if (subscribers.size === 1) startPolling()

    if (store.data) {
      // Show cached data straight away, then quietly check it is still current.
      revalidate()
    } else if (!summaryInFlight) {
      fetchSummary()
    }

    return () => {
      subscribers.delete(setState)
      if (subscribers.size === 0) stopPolling()
    }
  }, [])

  return {
    stats: state.data?.stats ?? null,
    recruitment: state.data?.recruitment ?? null,
    recentEmployees: state.data?.recentEmployees ?? [],
    pendingLeaveRequests: state.data?.pendingLeaveRequests ?? [],
    loading: state.loading && !state.data,
    refreshing: state.refreshing,
    error: state.error,
    refresh: refreshDashboard
  }
}
