import axiosClient from './axiosClient'

/** period is 'YYYY-MM'; omit it for the current month. */
export const getSalaries = (period) =>
  axiosClient.get('/payroll/salaries', { params: period ? { period } : {} })

export const generatePayroll = (period) =>
  axiosClient.post('/payroll/generate', null, { params: period ? { period } : {} })
