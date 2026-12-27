import { NavLink, Outlet, useNavigate, useLocation } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { Box, Typography, Avatar, IconButton, Badge, Tooltip } from '@mui/material'
import NotificationsNoneIcon from '@mui/icons-material/NotificationsNone'
import DashboardIcon from '@mui/icons-material/GridView'
import PeopleIcon from '@mui/icons-material/PeopleAltOutlined'
import AccessTimeIcon from '@mui/icons-material/AccessTimeOutlined'
import EventNoteIcon from '@mui/icons-material/EventNoteOutlined'
import PaidIcon from '@mui/icons-material/PaidOutlined'
import ApartmentIcon from '@mui/icons-material/ApartmentOutlined'
import WorkIcon from '@mui/icons-material/WorkOutlineOutlined'
import DescriptionIcon from '@mui/icons-material/DescriptionOutlined'
import AssessmentIcon from '@mui/icons-material/AssessmentOutlined'
import MailIcon from '@mui/icons-material/MailOutlineOutlined'
import { useAuth } from '../context/AuthContext'
import ErrorBoundary from './ErrorBoundary'
import TopBarUser from './TopBarUser'
import { displayName, displayRole } from '../utils/user'
import { getUnreadCount } from '../api/notificationApi'

const navItems = [
  { label: 'Dashboard', icon: <DashboardIcon fontSize="small" />, path: '/dashboard' },
  { label: 'Employees', icon: <PeopleIcon fontSize="small" />, path: '/employees' },
  { label: 'Attendance', icon: <AccessTimeIcon fontSize="small" />, path: '/attendance' },
  { label: 'Leave Requests', icon: <EventNoteIcon fontSize="small" />, path: '/leave-requests' },
  { label: 'Payroll', icon: <PaidIcon fontSize="small" />, path: '/payroll' },
  { label: 'Departments', icon: <ApartmentIcon fontSize="small" />, path: '/departments' },
  { label: 'Recruitment', icon: <WorkIcon fontSize="small" />, path: '/recruitment' },
  { label: 'Policy Documents', icon: <DescriptionIcon fontSize="small" />, path: '/policy-documents' },
  { label: 'Reports', icon: <AssessmentIcon fontSize="small" />, path: '/reports' },
  { label: 'Employee Requests', icon: <MailIcon fontSize="small" />, path: '/employee-requests' },
  { label: 'Notifications', icon: <NotificationsNoneIcon fontSize="small" />, path: '/notifications' },
]

export default function AdminLayout() {
  const { user, logoutUser } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [unreadCount, setUnreadCount] = useState(0)

  /**
   * Unread notification count for the bell badge. Refetched whenever the route changes
   * (so opening Notifications and marking items read updates the badge), and polled
   * periodically so new events show up without a manual refresh.
   */
  useEffect(() => {
    let cancelled = false
    const load = () => {
      getUnreadCount()
        .then(({ data }) => { if (!cancelled) setUnreadCount(data?.count ?? 0) })
        .catch(() => { /* badge is non-critical — stay silent */ })
    }
    load()
    const timer = setInterval(() => {
      if (document.visibilityState === 'visible') load()
    }, 30000)
    return () => { cancelled = true; clearInterval(timer) }
  }, [location.pathname])

  const handleLogout = () => {
    logoutUser()
    navigate('/login')
  }

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: '#f0efeb' }}>
      {/* Sidebar */}
      <Box sx={{ width: 220, bgcolor: '#2f4a3c', color: '#fff', display: 'flex', flexDirection: 'column',
                 position: 'sticky', top: 0, height: '100vh', flexShrink: 0, overflowY: 'auto' }}>
        <Box sx={{ p: 2.5, display: 'flex', alignItems: 'center', gap: 1.2 }}>
          <Box sx={{ width: 34, height: 34, bgcolor: '#456b57', display: 'flex',
                     alignItems: 'center', justifyContent: 'center', borderRadius: 1, fontWeight: 700 }}>
            M
          </Box>
          <Box>
            <Typography fontWeight={700} fontSize={14}>Meganar</Typography>
            <Typography fontSize={11} sx={{ opacity: 0.7 }}>Admin Panel</Typography>
          </Box>
        </Box>

        <Typography fontSize={11} sx={{ px: 2.5, pt: 2, pb: 1, opacity: 0.6, letterSpacing: 1 }}>
          ADMIN
        </Typography>

        <Box sx={{ flex: 1, px: 1.2 }}>
          {navItems.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              style={({ isActive }) => ({
                textDecoration: 'none',
                display: 'flex',
                alignItems: 'center',
                gap: 10,
                padding: '10px 12px',
                borderRadius: 6,
                marginBottom: 2,
                color: '#fff',
                background: isActive ? 'rgba(255,255,255,0.12)' : 'transparent',
                fontSize: 14
              })}
            >
              {item.icon}
              {item.label}
            </NavLink>
          ))}
        </Box>

        <Box sx={{ p: 2 }}>
          <Box
            onClick={handleLogout}
            sx={{ textAlign: 'center', py: 1, borderRadius: 1, bgcolor: '#25392e', cursor: 'pointer', fontSize: 14 }}
          >
            Sign Out
          </Box>
        </Box>
      </Box>

      {/* Main content */}
      <Box sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        <Box sx={{ height: 60, bgcolor: '#fff', borderBottom: '1px solid #eee', display: 'flex',
                   position: 'sticky', top: 0, zIndex: 10,
                   alignItems: 'center', justifyContent: 'flex-end', px: 3, gap: 2 }}>
          <Tooltip title={unreadCount > 0 ? `${unreadCount} unread notifications` : 'Notifications'}>
            <IconButton size="small" onClick={() => navigate('/notifications')} aria-label="Notifications">
              {/* badgeContent 0 renders nothing unless showZero, so the dot disappears once read */}
              <Badge color="error" badgeContent={unreadCount} max={99}>
                <NotificationsNoneIcon />
              </Badge>
            </IconButton>
          </Tooltip>
          <TopBarUser />
        </Box>

        <Box sx={{ p: 3, flex: 1 }}>
          <ErrorBoundary resetKey={location.pathname}>
            <Outlet />
          </ErrorBoundary>
        </Box>
      </Box>
    </Box>
  )
}
