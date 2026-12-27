import axiosClient from './axiosClient'

export const getPolicyDocuments = () => axiosClient.get('/policy-documents')

/** Multipart upload: name + optional description + file. */
export const uploadPolicyDocument = ({ name, description, file }) => {
  const form = new FormData()
  form.append('name', name)
  if (description) form.append('description', description)
  form.append('file', file)
  return axiosClient.post('/policy-documents', form)
}

/**
 * Files sit behind JWT auth, so we fetch them as a blob (token attached by the axios
 * interceptor) rather than navigating the browser to the URL, which wouldn't send the token.
 */
export const downloadPolicyDocument = (id) =>
  axiosClient.get(`/policy-documents/${id}/download`, { responseType: 'blob' })

export const previewPolicyDocument = (id) =>
  axiosClient.get(`/policy-documents/${id}/preview`, { responseType: 'blob' })

export const sharePolicyDocument = (id) => axiosClient.post(`/policy-documents/${id}/share`)

export const deletePolicyDocument = (id) => axiosClient.delete(`/policy-documents/${id}`)
