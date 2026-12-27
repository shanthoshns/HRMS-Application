import { useEffect, useState } from 'react'
import { Box, Typography, Paper, CircularProgress, Alert } from '@mui/material'
import { getMyPayslips } from '../../api/employeeSelfApi'

const rupee = (n) => {
  const v = Number(n ?? 0)
  return '₹' + v.toLocaleString('en-IN', { maximumFractionDigits: 0 })
}

/** One row in a payslip card. */
function Line({ label, value, color, bold }) {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'space-between', px: 2, py: 1.2,
               borderTop: '1px solid #f0f0f0' }}>
      <Typography variant="body2" sx={{ color: color || 'text.primary', fontWeight: bold ? 700 : 400 }}>
        {label}
      </Typography>
      <Typography variant="body2" sx={{ color: color || 'text.primary', fontWeight: bold ? 700 : 400 }}>
        {value}
      </Typography>
    </Box>
  )
}

export default function EmployeeSalaryPage() {
  const [slips, setSlips] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    getMyPayslips()
      .then(({ data }) => { if (!cancelled) setSlips(data) })
      .catch((err) => { if (!cancelled) setError(err.response?.data?.message || 'Could not load your salary details') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Salary</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        View payslips and salary details
      </Typography>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : slips.length === 0 ? (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 5, textAlign: 'center' }}>
          <Typography color="text.secondary">No payslips available yet.</Typography>
        </Paper>
      ) : (
        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, maxWidth: 640 }}>
          {slips.map((s, i) => (
            <Paper key={i} variant="outlined" elevation={0} sx={{ borderRadius: 2, overflow: 'hidden' }}>
              {/* Green header: month + net pay */}
              <Box sx={{ bgcolor: '#2f4a3c', color: '#fff', px: 2, py: 1.2,
                         display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <Typography fontWeight={700}>{s.payPeriod}</Typography>
                <Typography fontWeight={700}>{rupee(s.netPay)}</Typography>
              </Box>
              <Line label="Basic Salary" value={rupee(s.basicSalary)} />
              <Line label="Bonus" value={`+${rupee(s.bonus)}`} color="#256a3d" />
              <Line label="Deduction" value={`-${rupee(s.deduction)}`} color="#b3261e" />
              <Line label="Net Pay" value={rupee(s.netPay)} bold />
            </Paper>
          ))}
        </Box>
      )}
    </Box>
  )
}
