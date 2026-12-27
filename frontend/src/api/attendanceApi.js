import axiosClient from './axiosClient'

/** The signed-in employee's own record for a day (defaults to today). */
export const getMyAttendance = (date) =>
  axiosClient.get('/attendance/me', { params: date ? { date } : {} })

export const checkIn = (date) =>
  axiosClient.post('/attendance/check-in', null, { params: date ? { date } : {} })

export const checkOut = (date) =>
  axiosClient.post('/attendance/check-out', null, { params: date ? { date } : {} })

/** One row per active employee for the marking grid. */
export const getDailyAttendance = (date) =>
  axiosClient.get('/attendance/daily', { params: date ? { date } : {} })

/** Bulk save: { date, entries: [{ employeeId, status, checkIn, checkOut }] } */
export const markAttendance = (payload) =>
  axiosClient.post('/attendance/mark', payload)

export const getAttendanceLog = ({
  employeeId = '', from = '', to = '', status = '', page = 0, size = 10
} = {}) => {
  const params = { page, size }
  if (employeeId !== '' && employeeId != null) params.employeeId = employeeId
  if (from) params.from = from
  if (to) params.to = to
  if (status) params.status = status
  return axiosClient.get('/attendance/log', { params })
}

/** Aggregated history totals for a period. */
export const getAttendanceSummary = ({ employeeId = '', from = '', to = '' } = {}) => {
  const params = {}
  if (employeeId !== '' && employeeId != null) params.employeeId = employeeId
  if (from) params.from = from
  if (to) params.to = to
  return axiosClient.get('/attendance/summary', { params })
}
