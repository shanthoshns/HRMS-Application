import axiosClient from './axiosClient'

export const getReportsSummary = () =>
  axiosClient.get('/reports/summary')
