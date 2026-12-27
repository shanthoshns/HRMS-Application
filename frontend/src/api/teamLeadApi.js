import axiosClient from './axiosClient'

/** Manager Dashboard: stat cards + team list. */
export const getTlDashboard = (managerId) =>
  axiosClient.get('/teamlead/dashboard', { params: managerId ? { managerId } : {} })

/** Any lead's team — HR/Admin oversight. */
export const getTeamOf = (managerId) => axiosClient.get(`/teamlead/team/${managerId}`)

/** The signed-in lead's direct reports. */
export const getMyTeam = () => axiosClient.get('/teamlead/my-team')

/** Leave requests raised by the lead's team. */
export const getTeamLeaves = () => axiosClient.get('/teamlead/leave-requests')

export const approveTeamLeave = (id) => axiosClient.post(`/teamlead/leave-requests/${id}/approve`)
export const rejectTeamLeave = (id) => axiosClient.post(`/teamlead/leave-requests/${id}/reject`)

/** Endorse and hand the final decision to HR. */
export const moveLeaveToHr = (id) => axiosClient.post(`/teamlead/leave-requests/${id}/move-to-hr`)

/** Assign or clear an employee's reporting lead. */
export const assignManager = (employeeId, managerId) =>
  axiosClient.put(`/teamlead/employees/${employeeId}/manager`, { managerId })

/** Employees flagged as team leads — powers the team pickers. */
export const getTeamLeads = () => axiosClient.get('/teamlead/leads')

// ---- Project Board ----
export const getBoard = (ownerId) =>
  axiosClient.get('/teamlead/board', { params: ownerId ? { ownerId } : {} })
export const createProject = (payload) => axiosClient.post('/teamlead/board/projects', payload)
export const deleteProject = (id) => axiosClient.delete(`/teamlead/board/projects/${id}`)
export const createTask = (payload) => axiosClient.post('/teamlead/board/tasks', payload)
export const moveTask = (id, status) =>
  axiosClient.patch(`/teamlead/board/tasks/${id}/status`, { status })
export const deleteTask = (id) => axiosClient.delete(`/teamlead/board/tasks/${id}`)

// ---- Performance reviews ----
export const getReviews = (managerId) =>
  axiosClient.get('/teamlead/reviews', { params: managerId ? { managerId } : {} })
export const createReview = (payload) => axiosClient.post('/teamlead/reviews', payload)
export const updateReview = (id, payload) => axiosClient.put(`/teamlead/reviews/${id}`, payload)
export const deleteReview = (id) => axiosClient.delete(`/teamlead/reviews/${id}`)

// ---- Announcements ----
export const getAnnouncements = () => axiosClient.get('/teamlead/announcements')
export const postAnnouncement = (payload) => axiosClient.post('/teamlead/announcements', payload)
export const deleteAnnouncement = (id) => axiosClient.delete(`/teamlead/announcements/${id}`)

// ---- Timesheets (hours derived from attendance) ----
export const getTimesheets = ({ managerId, week } = {}) =>
  axiosClient.get('/teamlead/timesheets', {
    params: { ...(managerId ? { managerId } : {}), ...(week ? { week } : {}) }
  })
export const approveTimesheet = (employeeId, weekStart, remarks) =>
  axiosClient.post(`/teamlead/timesheets/${employeeId}/approve`, { weekStart, remarks })
export const rejectTimesheet = (employeeId, weekStart, remarks) =>
  axiosClient.post(`/teamlead/timesheets/${employeeId}/reject`, { weekStart, remarks })

/** Certificate attached to a team member's leave request, as an authed blob. */
export const getTeamLeaveCertificate = (leaveId) =>
  axiosClient.get(`/leave-requests/${leaveId}/certificate`, { responseType: 'blob' })

/** Team messages: a lead posts to their team; members read their lead's thread. */
export const getTeamMessages = () => axiosClient.get('/teamlead/messages')
export const postTeamMessage = (body) => axiosClient.post('/teamlead/messages', { body })
