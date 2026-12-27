import axiosClient from './axiosClient'

/** status is optional: 'IN_REVIEW' | 'APPROVED' | 'REJECTED' | 'ALL'. */
export const getEmployeeRequests = (status) =>
  axiosClient.get('/employee-requests', { params: status && status !== 'ALL' ? { status } : {} })

export const getEmployeeRequestStats = () => axiosClient.get('/employee-requests/stats')

export const getEmployeeRequest = (id) => axiosClient.get(`/employee-requests/${id}`)

export const approveEmployeeRequest = (id, remarks) =>
  axiosClient.post(`/employee-requests/${id}/approve`, { remarks: remarks || null })

export const rejectEmployeeRequest = (id, remarks) =>
  axiosClient.post(`/employee-requests/${id}/reject`, { remarks: remarks || null })
