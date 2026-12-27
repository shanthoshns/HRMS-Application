import axiosClient from './axiosClient'

export const login = (email, password) =>
  axiosClient.post('/auth/login', { email, password })

export const signup = (fullName, email, password, confirmPassword) =>
  axiosClient.post('/auth/signup', { fullName, email, password, confirmPassword })

/** Step 1 of forgot-password: ask the server to email a single-use reset code. */
export const requestPasswordReset = (email) =>
  axiosClient.post('/auth/reset-password', { email })

/** Step 2: submit the emailed code with the new password to complete the reset. */
export const resetPassword = (email, token, newPassword, confirmPassword) =>
  axiosClient.post('/auth/reset-password', { email, token, newPassword, confirmPassword })

/** Identity of the signed-in account (name, email, role). Requires a valid token. */
export const me = () => axiosClient.get('/auth/me')

/** Replaces the signed-in user's own password (also clears the first-login lock). */
export const changePassword = (currentPassword, newPassword, confirmPassword) =>
  axiosClient.post('/auth/change-password', { currentPassword, newPassword, confirmPassword })
