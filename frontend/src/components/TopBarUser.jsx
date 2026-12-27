import { Box, Avatar, Tooltip, Typography } from '@mui/material'
import { useAuth } from '../context/AuthContext'
import { initials, displayName, displayRole } from '../utils/user'

/**
 * Avatar + name + position of the signed-in person, shown at the top right of every module.
 *
 * Per company request: the name and position appear HERE (top right) and are NOT shown in
 * the left green sidebar (which keeps only the avatar).
 */
export default function TopBarUser({ compact = false }) {
  const { user } = useAuth()
  void compact
  return (
    <Tooltip title={user?.email || ''}>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.2, minWidth: 0 }}>
        <Avatar sx={{ width: 34, height: 34, bgcolor: '#2f4a3c', fontSize: 12 }}>
          {initials(user)}
        </Avatar>
        <Box sx={{ minWidth: 0 }}>
          <Typography fontSize={14} fontWeight={700} lineHeight={1.2} noWrap>
            {displayName(user)}
          </Typography>
          <Typography fontSize={12} color="text.secondary" noWrap>
            {displayRole(user)}
          </Typography>
        </Box>
      </Box>
    </Tooltip>
  )
}
