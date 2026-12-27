import axios from 'axios'

const axiosClient = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' }
})

axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('hrms_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  // For file uploads the body is FormData: drop the default JSON content-type so the
  // browser sets multipart/form-data with the correct boundary. Otherwise the server
  // rejects the upload with "Content-Type 'application/json' is not supported".
  if (config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }
  return config
})

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    /*
     * The server blocks every protected endpoint while a temporary password is still in
     * use (PasswordChangeFilter). Treat that as a routing instruction rather than an
     * error the user has to decipher.
     */
    if (error.response?.status === 403
        && error.response?.data?.code === 'PASSWORD_CHANGE_REQUIRED'
        && !window.location.pathname.startsWith('/change-password')) {
      window.location.href = '/change-password'
      return Promise.reject(error)
    }

    if (error.response && error.response.status === 401) {
      localStorage.removeItem('hrms_token')
      localStorage.removeItem('hrms_user')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export default axiosClient
