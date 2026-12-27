/**
 * Display helpers for the signed-in account.
 *
 * The name comes from the linked employee record and is returned by /auth/login and
 * /auth/me. Accounts with no employee row (e.g. the bootstrap ADMIN) fall back to the
 * local part of the email so the header is never blank.
 */

const ROLE_LABELS = {
  ADMIN: 'Administrator',
  HR: 'HR Manager',
  MANAGER: 'Manager',
  TEAM_LEAD: 'Team Lead',
  EMPLOYEE: 'Employee',
  INTERN: 'Intern'
}

/** Full name of the signed-in person, with sensible fallbacks. */
export function displayName(user) {
  if (user?.fullName && user.fullName.trim()) return user.fullName.trim()
  if (user?.email) return user.email.split('@')[0]
  return 'User'
}

/** Up to two letters for the avatar: initials of the name, else the first letters of the email. */
export function initials(user) {
  const name = displayName(user)
  const parts = name.split(/[\s._-]+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase()
  return name.slice(0, 2).toUpperCase()
}

/** Human-readable role, e.g. TEAM_LEAD → "Team Lead". */
export function roleLabel(role) {
  if (!role) return ''
  return ROLE_LABELS[role] || role.replace(/_/g, ' ')
}

/**
 * What to show under a person's name in the panel header/sidebar.
 *
 * For anyone on the Team Lead panel (login role TEAM_LEAD or MANAGER) we always show the
 * role label ("Team Lead" / "Manager") rather than their employee job title — a person
 * whose title happens to be "Manager" but who signs in as a lead should read "Team Lead".
 * Everyone else prefers their job title (e.g. the admin shows "Admin"), falling back to
 * the login-role label.
 */
export function displayRole(user) {
  if (user?.role === 'TEAM_LEAD' || user?.role === 'MANAGER') {
    return roleLabel(user.role)
  }
  if (user?.position && user.position.trim()) return user.position.trim()
  return roleLabel(user?.role)
}
