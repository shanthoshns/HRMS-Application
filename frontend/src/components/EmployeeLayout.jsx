import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate, useLocation } from 'react-router-dom'
import { Box, Typography, Avatar, IconButton, Badge, Tooltip } from '@mui/material'
import PersonIcon from '@mui/icons-material/PersonOutlineOutlined'
import AccessTimeIcon from '@mui/icons-material/AccessTimeOutlined'
import EventNoteIcon from '@mui/icons-material/EventNoteOutlined'
import PaymentsIcon from '@mui/icons-material/PaymentsOutlined'
import InboxIcon from '@mui/icons-material/MoveToInboxOutlined'
import BoardIcon from '@mui/icons-material/DashboardCustomizeOutlined'
import LogoutIcon from '@mui/icons-material/LogoutOutlined'
import NotificationsNoneIcon from '@mui/icons-material/NotificationsNone'
import { useAuth } from '../context/AuthContext'
import ErrorBoundary from './ErrorBoundary'
import TopBarUser from './TopBarUser'
import { displayName, displayRole } from '../utils/user'
import { getMyUnreadCount } from '../api/employeeSelfApi'

/** Sidebar for the Employee self-service panel. */
// Order follows the Figma exactly. There is no Dashboard in the design.
const NAV = [
  { label: 'My Profile', icon: <PersonIcon fontSize="small" />, path: '/emp/profile' },
  { label: 'Attendance', icon: <AccessTimeIcon fontSize="small" />, path: '/emp/attendance' },
  { label: 'My Leaves', icon: <EventNoteIcon fontSize="small" />, path: '/emp/leaves' },
  { label: 'My Project', icon: <BoardIcon fontSize="small" />, path: '/emp/projects' },
  { label: 'My Salary', icon: <PaymentsIcon fontSize="small" />, path: '/emp/salary' },
  { label: 'My Requests', icon: <InboxIcon fontSize="small" />, path: '/emp/requests' },
  { label: 'Notifications', icon: <NotificationsNoneIcon fontSize="small" />, path: '/emp/notifications' }
]

export default function EmployeeLayout() {
  const { user, logoutUser } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [unreadCount, setUnreadCount] = useState(0)

  useEffect(() => {
    let cancelled = false
    getMyUnreadCount()
      .then(({ data }) => { if (!cancelled) setUnreadCount(data?.count ?? 0) })
      .catch(() => {})
    return () => { cancelled = true }
  }, [location.pathname])

  const handleLogout = () => {
    logoutUser()
    navigate('/login')
  }

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: '#eef2ee' }}>
      {/* Sidebar */}
      <Box sx={{ width: 230, bgcolor: '#2f4a3c', color: '#fff', display: 'flex', flexDirection: 'column',
                 position: 'sticky', top: 0, height: '100vh', flexShrink: 0, overflowY: 'auto' }}>
        <Box sx={{ p: 2, display: 'flex', alignItems: 'center', gap: 1.5 }}>
          <Avatar sx={{ width: 34, height: 34, bgcolor: '#456e58', fontSize: 14 }}>M</Avatar>
          <Box>
            <Typography fontWeight={700} fontSize={14} lineHeight={1.2}>Meganar</Typography>
            <Typography fontSize={11} sx={{ opacity: 0.75 }}>Employee Panel</Typography>
          </Box>
        </Box>

        <Typography fontSize={10} sx={{ px: 2, opacity: 0.6, letterSpacing: 1 }}>EMPLOYEE</Typography>

        <Box sx={{ flex: 1, mt: 1 }}>
          {NAV.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              style={({ isActive }) => ({
                display: 'flex', alignItems: 'center', gap: 10,
                padding: '10px 16px', color: '#fff', textDecoration: 'none',
                fontSize: 13.5,
                background: isActive ? 'rgba(255,255,255,0.14)' : 'transparent',
                borderLeft: isActive ? '3px solid #fff' : '3px solid transparent'
              })}
            >
              {item.icon}{item.label}
            </NavLink>
          ))}
        </Box>

        <Box
          onClick={handleLogout}
          sx={{ m: 2, p: 1, borderRadius: 1, textAlign: 'center', cursor: 'pointer',
                bgcolor: 'rgba(255,255,255,0.1)', fontSize: 13,
                display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 1 }}
        >
          <LogoutIcon fontSize="small" /> Sign Out
        </Box>
      </Box>

      {/* Main */}
      <Box sx={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        <Box sx={{ bgcolor: '#fff', px: 3, py: 1.5, display: 'flex', alignItems: 'center',
                   position: 'sticky', top: 0, zIndex: 10,
                   justifyContent: 'flex-end', gap: 2, borderBottom: '1px solid #e8e8e8' }}>
          <Typography fontSize={13} sx={{ bgcolor: '#f2f2f2', px: 1.5, py: 0.5, borderRadius: 1 }}>
            {displayRole(user) || 'Employee'}
          </Typography>
          <Tooltip title={unreadCount > 0 ? `${unreadCount} unread notifications` : 'Notifications'}>
            <IconButton size="small" onClick={() => navigate('/emp/notifications')}>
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
