import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate, useLocation } from 'react-router-dom'
import { Box, Typography, Avatar, IconButton, Badge, Tooltip } from '@mui/material'
import DashboardIcon from '@mui/icons-material/GridViewOutlined'
import PeopleIcon from '@mui/icons-material/PeopleAltOutlined'
import EventNoteIcon from '@mui/icons-material/EventNoteOutlined'
import AccessTimeIcon from '@mui/icons-material/AccessTimeOutlined'
import TimesheetIcon from '@mui/icons-material/ViewWeekOutlined'
import BoardIcon from '@mui/icons-material/DashboardCustomizeOutlined'
import StarIcon from '@mui/icons-material/StarOutlineOutlined'
import CampaignIcon from '@mui/icons-material/CampaignOutlined'
import LogoutIcon from '@mui/icons-material/LogoutOutlined'
import NotificationsNoneIcon from '@mui/icons-material/NotificationsNone'
import { useAuth } from '../context/AuthContext'
import ErrorBoundary from './ErrorBoundary'
import TopBarUser from './TopBarUser'
import { displayName, displayRole } from '../utils/user'
import { getUnreadCount } from '../api/notificationApi'

/** Sidebar for the Team Lead / Project Manager panel, mirroring the Figma design. */
const NAV = [
  { label: 'Dashboard', icon: <DashboardIcon fontSize="small" />, path: '/tl/dashboard' },
  { label: 'My Team', icon: <PeopleIcon fontSize="small" />, path: '/tl/my-team' },
  { label: 'Leave Requests', icon: <EventNoteIcon fontSize="small" />, path: '/tl/leave-requests' },
  { label: 'Attendance', icon: <AccessTimeIcon fontSize="small" />, path: '/tl/attendance' },
  { label: 'Time sheets', icon: <TimesheetIcon fontSize="small" />, path: '/tl/timesheets' },
  { label: 'Project Board', icon: <BoardIcon fontSize="small" />, path: '/tl/project-board' },
  { label: 'Performance Reviews', icon: <StarIcon fontSize="small" />, path: '/tl/performance-reviews' },
  { label: 'Announcements', icon: <CampaignIcon fontSize="small" />, path: '/tl/announcements' }
]

export default function TeamLeadLayout() {
  const { user, logoutUser } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [unreadCount, setUnreadCount] = useState(0)

  useEffect(() => {
    let cancelled = false
    getUnreadCount()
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
            <Typography fontSize={11} sx={{ opacity: 0.75 }}>Project Manager Panel</Typography>
          </Box>
        </Box>

        <Typography fontSize={10} sx={{ px: 2, opacity: 0.6, letterSpacing: 1 }}>ADMIN</Typography>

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
            {displayRole(user) || 'Manager/TL'}
          </Typography>
          <Tooltip title={unreadCount > 0 ? `${unreadCount} unread notifications` : 'Notifications'}>
            <IconButton size="small" onClick={() => navigate('/tl/notifications')}>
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
