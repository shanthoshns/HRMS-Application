import axiosClient from './axiosClient'

/**
 * Paged + searched + filtered listing.
 * Empty filters are stripped so the backend treats them as "no filter" rather than
 * receiving the literal string "undefined".
 */
export const getEmployees = ({
  search = '',
  departmentId = '',
  status = '',
  page = 0,
  size = 10,
  sortBy = 'employeeId',
  direction = 'desc'
} = {}) => {
  const params = { page, size, sortBy, direction }
  if (search) params.search = search
  if (departmentId !== '' && departmentId != null) params.departmentId = departmentId
  if (status) params.status = status

  return axiosClient.get('/employees', { params })
}

/** Whole roster, unpaged — for dropdowns and the Attendance/Payroll/Reports modules. */
export const getEmployeeLookup = () =>
  axiosClient.get('/employees/lookup')

export const getEmployee = (id) =>
  axiosClient.get(`/employees/${id}`)

export const createEmployee = (payload) =>
  axiosClient.post('/employees', payload)

export const updateEmployee = (id, payload) =>
  axiosClient.put(`/employees/${id}`, payload)

export const deleteEmployee = (id) =>
  axiosClient.delete(`/employees/${id}`)

/** Promote or demote an employee as a team lead. */
export const setTeamLead = (id, teamLead) =>
  axiosClient.put(`/employees/${id}/team-lead`, { teamLead })

/** Issues a fresh temporary password and re-sends the welcome email. */
export const resendCredentials = (id) =>
  axiosClient.post(`/employees/${id}/resend-credentials`)
