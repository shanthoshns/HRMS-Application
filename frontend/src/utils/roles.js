/**
 * Single source of truth for what each role may reach and where it lands.
 *
 * IMPORTANT: this is a *navigation* convenience only. The role comes from the JWT the
 * server issued after checking the database — the user never declares it. Every endpoint
 * is independently gated in SecurityConfig, so editing anything here cannot grant access.
 */

export const ROLES = {
  ADMIN: 'ADMIN',
  HR: 'HR',
  MANAGER: 'MANAGER',
  TEAM_LEAD: 'TEAM_LEAD',
  EMPLOYEE: 'EMPLOYEE',
  INTERN: 'INTERN'
}

/** Roles that can use the HR/Admin panel. */
export const ADMIN_ROLES = [ROLES.ADMIN, ROLES.HR]

/** Roles that can use the Team Lead panel (admins/HR get oversight). */
export const TEAM_LEAD_ROLES = [ROLES.TEAM_LEAD, ROLES.MANAGER, ROLES.ADMIN, ROLES.HR]
export const EMPLOYEE_ROLES = [ROLES.EMPLOYEE, ROLES.INTERN]

/** Where a role should land straight after signing in. */
export function landingPathFor(role) {
  switch (role) {
    case ROLES.ADMIN:
    case ROLES.HR:
      return '/dashboard'
    case ROLES.TEAM_LEAD:
    case ROLES.MANAGER:
      return '/tl/dashboard'
    case ROLES.EMPLOYEE:
    case ROLES.INTERN:
      return '/emp/profile'
    default:
      return '/emp/profile'
  }
}

export const hasRole = (user, allowed) =>
  Boolean(user?.role) && allowed.includes(user.role)

/** True when the user is HR/Admin viewing the TL panel rather than leading a team. */
export const isOversight = (user) => ADMIN_ROLES.includes(user?.role)
