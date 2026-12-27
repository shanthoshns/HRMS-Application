import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { hasRole, landingPathFor } from '../utils/roles'

/**
 * Route guard.
 *
 * - Not signed in            -> /login
 * - Signed in, role allowed  -> render
 * - Signed in, role not allowed -> bounce to that role's own landing page
 *
 * Omit `allowedRoles` to require only that the user is signed in.
 */
export default function ProtectedRoute({ children, allowedRoles }) {
  const { user } = useAuth()

  if (!user) {
    return <Navigate to="/login" replace />
  }

  /*
   * Mirror of the server-side PasswordChangeFilter. This is convenience, not security —
   * the API refuses the same requests regardless of what the router does.
   */
  if (user.mustChangePassword) {
    return <Navigate to="/change-password" replace />
  }

  if (allowedRoles && !hasRole(user, allowedRoles)) {
    return <Navigate to={landingPathFor(user.role)} replace />
  }

  return children
}
