import axiosClient from './axiosClient'

// Employee self-service endpoints. Every call returns the logged-in employee's OWN data,
// scoped server-side by /api/me/** — no ids are passed from the client.

export const getMyProfile = () => axiosClient.get('/me/profile')
export const updateMyProfile = (payload) => axiosClient.put('/me/profile', payload)

export const getMyLeaves = () => axiosClient.get('/me/leave-requests')
export const applyForLeave = (payload) => axiosClient.post('/me/leave-requests', payload)

export const getMyRequests = () => axiosClient.get('/me/requests')
export const createMyRequest = (payload) => axiosClient.post('/me/requests', payload)

export const getMyTasks = () => axiosClient.get('/me/tasks')
export const getMyPayslips = () => axiosClient.get('/me/payslips')
export const getMyReviews = () => axiosClient.get('/me/reviews')

export const getMyNotifications = () => axiosClient.get('/me/notifications')
export const getMyUnreadCount = () => axiosClient.get('/me/notifications/unread-count')

export const getMyAttendanceLog = (params) => axiosClient.get('/me/attendance/log', { params })
export const getMyAttendanceSummary = (params) => axiosClient.get('/me/attendance/summary', { params })

// Check-in/out use the SHARED attendance endpoints (open to any authenticated employee),
// not /me — the employee records their own day the same way everyone does.
export const getMyTodayAttendance = () => axiosClient.get('/attendance/me')
export const checkIn = () => axiosClient.post('/attendance/check-in')
export const checkOut = () => axiosClient.post('/attendance/check-out')

// Team messages posted by this employee's team lead (their manager's thread).
export const getMyTeamMessages = () => axiosClient.get('/me/team-messages')

// Create a request WITH an optional attachment (multipart). Pass a FormData built by the page.
export const createMyRequestMultipart = (formData) =>
  axiosClient.post('/me/requests', formData, { headers: { 'Content-Type': 'multipart/form-data' } })

// Mark a single notification read, or all of mine read (reuses the shared notification endpoints).
export const markNotificationRead = (id) => axiosClient.patch(`/notifications/${id}/read`)
export const markAllNotificationsRead = () => axiosClient.post('/notifications/read-all')

// Employee posts a reply into their team message thread (two-way).
export const postMyTeamMessage = (body) => axiosClient.post('/me/team-messages', { body })
