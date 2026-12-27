import { useEffect, useState } from 'react'
import { Box, TextField, MenuItem, Typography } from '@mui/material'
import { getTeamLeads } from '../api/teamLeadApi'
import { useAuth } from '../context/AuthContext'
import { isOversight } from '../utils/roles'

/**
 * Shown only to HR/Admin inside the Team Lead panel.
 *
 * A lead sees their own team implicitly; HR/Admin have no team of their own, so without
 * this they'd see an empty screen. Picking a lead here scopes the view to that team.
 */
export default function TeamPicker({ value, onChange }) {
  const { user } = useAuth()
  const [leads, setLeads] = useState([])

  useEffect(() => {
    if (!isOversight(user)) return
    getTeamLeads()
      .then(({ data }) => setLeads(data))
      .catch(() => setLeads([]))
  }, [user])

  if (!isOversight(user)) return null

  return (
    <Box sx={{ mb: 2, display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
      <Typography fontSize={13} color="text.secondary">Viewing team of:</Typography>
      <TextField
        select size="small" sx={{ minWidth: 240 }}
        value={value ?? ''}
        onChange={(e) => onChange(e.target.value === '' ? null : Number(e.target.value))}
      >
        <MenuItem value="">— choose a team lead —</MenuItem>
        {leads.length === 0 && (
          <MenuItem value="" disabled>
            No team leads yet — use "Make TL" on the Employees screen
          </MenuItem>
        )}
        {leads.map((l) => (
          <MenuItem key={l.employeeId} value={l.employeeId}>
            {l.fullName}{l.roleTitle ? ` · ${l.roleTitle}` : ''}
          </MenuItem>
        ))}
      </TextField>
    </Box>
  )
}
