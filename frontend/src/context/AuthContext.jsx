import { createContext, useContext, useEffect, useState } from 'react'
import { me as fetchMe } from '../api/authApi'

const AuthContext = createContext(null)

const STORAGE_KEY = 'hrms_user'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const stored = localStorage.getItem(STORAGE_KEY)
    return stored ? JSON.parse(stored) : null
  })

  /**
   * Re-hydrate the profile on load. Sessions created before the name was returned by the
   * server (and accounts whose employee record was linked later) only have an email in
   * storage, so the header would otherwise fall back to the email prefix forever.
   * Failure is non-fatal: the 401 interceptor already handles an expired token.
   */
  useEffect(() => {
    if (!localStorage.getItem('hrms_token')) return
    let cancelled = false
    fetchMe()
      .then(({ data }) => {
        if (cancelled || !data) return
        const profile = {
          email: data.email,
          role: data.role,
          fullName: data.fullName,
          mustChangePassword: Boolean(data.mustChangePassword),
          position: data.position || null
        }
        localStorage.setItem(STORAGE_KEY, JSON.stringify(profile))
        setUser(profile)
      })
      .catch(() => { /* keep whatever is in storage */ })
    return () => { cancelled = true }
  }, [])

  const loginUser = (token, email, role, fullName, mustChangePassword = false, position = null) => {
    const profile = { email, role, fullName: fullName || null, mustChangePassword, position }
    localStorage.setItem('hrms_token', token)
    localStorage.setItem(STORAGE_KEY, JSON.stringify(profile))
    setUser(profile)
  }

  /** Called after a successful password change so the first-login lock is lifted. */
  const clearPasswordChangeFlag = () => {
    setUser((current) => {
      if (!current) return current
      const profile = { ...current, mustChangePassword: false }
      localStorage.setItem(STORAGE_KEY, JSON.stringify(profile))
      return profile
    })
  }

  const logoutUser = () => {
    localStorage.removeItem('hrms_token')
    localStorage.removeItem(STORAGE_KEY)
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, loginUser, logoutUser, clearPasswordChangeFlag }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
