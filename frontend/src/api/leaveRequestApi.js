import axiosClient from './axiosClient'

export const getLeaveRequests = (status) =>
  axiosClient.get('/leave-requests', { params: status && status !== 'ALL' ? { status } : {} })

export const getLeaveStats = () => axiosClient.get('/leave-requests/stats')
export const getLeaveRequest = (id) => axiosClient.get(`/leave-requests/${id}`)
export const approveLeaveRequest = (id) => axiosClient.post(`/leave-requests/${id}/approve`)
export const rejectLeaveRequest = (id) => axiosClient.post(`/leave-requests/${id}/reject`)

/** Fetches the certificate attached to a leave request as a blob (authed). */
export const getLeaveCertificate = (id) =>
  axiosClient.get(`/leave-requests/${id}/certificate`, { responseType: 'blob' })
