import { Box, Typography, Paper } from '@mui/material'

/**
 * Placeholder for the Team Lead screens that need their own tables
 * (Timesheets, Project Board, Performance Reviews, Announcements).
 * Keeps the navigation complete instead of dead-ending on a blank route.
 */
export default function TlPlaceholderPage({ title, description }) {
  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>{title}</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>{description}</Typography>
      <Paper variant="outlined" elevation={0} sx={{ p: 6, borderRadius: 2, textAlign: 'center' }}>
        <Typography color="text.secondary">
          This screen is part of the next build slice.
        </Typography>
        <Typography color="text.secondary" fontSize={13} sx={{ mt: 0.5 }}>
          It needs its own database tables, which are coming in the next step.
        </Typography>
      </Paper>
    </Box>
  )
}
