import axiosClient from './axiosClient'

/** Full dashboard payload: stats, recent employees, pending leave requests. */
export const getDashboardSummary = () =>
  axiosClient.get('/dashboard/summary')

/** Tiny change-marker used to decide whether the summary needs refetching. */
export const getDashboardVersion = () =>
  axiosClient.get('/dashboard/version')
