import axiosClient from './axiosClient'

// ----- Job postings -----
export const getJobs = () => axiosClient.get('/recruitment/jobs')
export const getJob = (id) => axiosClient.get(`/recruitment/jobs/${id}`)
export const createJob = (payload) => axiosClient.post('/recruitment/jobs', payload)
export const updateJob = (id, payload) => axiosClient.put(`/recruitment/jobs/${id}`, payload)
export const closeJob = (id) => axiosClient.post(`/recruitment/jobs/${id}/close`)
export const reopenJob = (id) => axiosClient.post(`/recruitment/jobs/${id}/reopen`)
export const deleteJob = (id) => axiosClient.delete(`/recruitment/jobs/${id}`)

// ----- Applicants / pipeline -----
export const getApplicants = () => axiosClient.get('/recruitment/applicants')
export const getPipeline = () => axiosClient.get('/recruitment/applicants/pipeline')
export const changeStage = (id, stage) =>
  axiosClient.patch(`/recruitment/applicants/${id}/stage`, { stage })

// ----- Interviews -----
export const scheduleInterview = (applicantId, payload) =>
  axiosClient.post(`/recruitment/applicants/${applicantId}/interviews`, payload)
export const getInterviews = (applicantId) =>
  axiosClient.get(`/recruitment/applicants/${applicantId}/interviews`)
