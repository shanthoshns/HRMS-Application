import axios from 'axios'

/**
 * Public careers client — deliberately NOT the shared axiosClient.
 * The shared one attaches the admin JWT and redirects to /login on 401, which would
 * break an unauthenticated visitor. These endpoints are whitelisted server-side.
 */
const publicClient = axios.create({ baseURL: '/api' })

export const getOpenJobs = () => publicClient.get('/careers/jobs')

export const getOpenJob = (id) => publicClient.get(`/careers/jobs/${id}`)

/** Multipart application submission. */
export const applyToJob = (jobId, { name, email, phone, coverLetter, resume }) => {
  const form = new FormData()
  form.append('name', name)
  form.append('email', email)
  if (phone) form.append('phone', phone)
  if (coverLetter) form.append('coverLetter', coverLetter)
  form.append('resume', resume)
  return publicClient.post(`/careers/jobs/${jobId}/apply`, form)
}
