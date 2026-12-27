import { Dialog, DialogTitle, DialogContent, DialogActions, Button, Typography, Box, Grid, Avatar, IconButton } from '@mui/material'
import CloseIcon from '@mui/icons-material/Close'

export default function EmployeeViewModal({ open, onClose, employee }) {
  if (!employee) return null

  const field = (label, value) => (
    <Grid item xs={6}>
      <Box sx={{ bgcolor: '#f5f5f5', borderRadius: 1, p: 1.5 }}>
        <Typography variant="caption" color="text.secondary">{label}</Typography>
        <Typography fontWeight={600}>{value || '—'}</Typography>
      </Box>
    </Grid>
  )

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography fontWeight={700} variant="h6">Employee Profile</Typography>
        <IconButton onClick={onClose}><CloseIcon /></IconButton>
      </DialogTitle>
      <DialogContent dividers>
        <Box sx={{ textAlign: 'center', mb: 3 }}>
          <Avatar sx={{ width: 72, height: 72, bgcolor: '#e0e0e0', color: '#555', fontSize: 28, mx: 'auto', mb: 1 }}>
            {employee.fullName?.[0]?.toUpperCase()}
          </Avatar>
          <Typography variant="h6" fontWeight={700}>{employee.fullName}</Typography>
          <Typography color="text.secondary">{employee.roleTitle} · {employee.departmentName}</Typography>
        </Box>
        <Grid container spacing={2}>
          {field('EMAIL', employee.email)}
          {field('PHONE', employee.phone)}
          {field('DEPARTMENT', employee.departmentName)}
          {field('JOINING DATE', employee.joiningDate)}
          {field('BASIC SALARY', `₹${Number(employee.basicSalary).toLocaleString('en-IN')}`)}
          {field('STATUS', employee.status)}
        </Grid>
      </DialogContent>
      <DialogActions sx={{ p: 2 }}>
        <Button onClick={onClose} variant="outlined">Close</Button>
      </DialogActions>
    </Dialog>
  )
}
