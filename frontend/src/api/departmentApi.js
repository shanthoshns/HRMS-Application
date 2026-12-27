import axiosClient from './axiosClient'

/** Each department carries a live employeeCount computed from the employees table. */
export const getDepartments = () =>
  axiosClient.get('/departments')

export const createDepartment = (payload) =>
  axiosClient.post('/departments', payload)

export const deleteDepartment = (id) =>
  axiosClient.delete(`/departments/${id}`)

/** Set or clear a department's head. Pass null to clear. */
export const setDepartmentHead = (id, headEmployeeId) =>
  axiosClient.put(`/departments/${id}/head`, { headEmployeeId })
