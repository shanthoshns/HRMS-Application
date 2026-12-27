import { useEffect, useState } from 'react'
import {
  Box, Typography, Table, TableHead, TableRow, TableCell, TableBody, Button,
  Dialog, DialogTitle, DialogContent, DialogActions, CircularProgress, Snackbar, Alert
} from '@mui/material'
import { getSalaries, generatePayroll } from '../api/payrollApi'
import { refreshDashboard } from '../hooks/useDashboard'

const inr = (n) => `₹${Number(n ?? 0).toLocaleString('en-IN')}`

/** Current pay period, matching the payroll.pay_period format ('YYYY-MM'). */
const currentPeriod = () => new Date().toISOString().slice(0, 7)

const periodLabel = (period) => {
  if (!period) return ''
  const [year, month] = period.split('-')
  return new Date(Number(year), Number(month) - 1, 1)
    .toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })
}

export default function PayrollPage() {
  const [salaries, setSalaries] = useState([])
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [period] = useState(currentPeriod)

  const [slipOpen, setSlipOpen] = useState(false)
  const [slip, setSlip] = useState(null)
  const [generatedOpen, setGeneratedOpen] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'error' })

  /**
   * Rows come from the employees table: every active employee has a salary line, so a
   * newly created employee shows up here straight away. Once payroll is generated for
   * the period the stored figures replace the calculated preview.
   */
  const load = async () => {
    setLoading(true)
    try {
      const { data } = await getSalaries(period)
      setSalaries(data)
    } catch {
      setSnackbar({ open: true, message: 'Failed to load payroll', severity: 'error' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [period])

  const handleGenerate = async () => {
    setGenerating(true)
    try {
      const { data } = await generatePayroll(period)
      setSalaries(data)
      setGeneratedOpen(true)
      refreshDashboard()
    } catch (err) {
      setSnackbar({
        open: true,
        message: err.response?.data?.message || 'Failed to generate payroll',
        severity: 'error'
      })
    } finally {
      setGenerating(false)
    }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Payroll</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Manage salaries and payslips
      </Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 2 }}>
          <Typography fontWeight={700}>Employee Salaries</Typography>
          <Button
            variant="contained"
            sx={{ bgcolor: '#2f4a3c' }}
            onClick={handleGenerate}
            disabled={generating || loading}
          >
            {generating ? 'Generating…' : 'Generate Payroll'}
          </Button>
        </Box>

        <Table>
          <TableHead>
            <TableRow>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>EMPLOYEE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>DEPARTMENT</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>BASIC SALARY</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>BONUS</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>DEDUCTION</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>NET PAY</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ACTION</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4 }}>
                  <CircularProgress size={24} />
                </TableCell>
              </TableRow>
            )}
            {!loading && salaries.length === 0 && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4, color: '#999' }}>
                  No employees on payroll yet.
                </TableCell>
              </TableRow>
            )}
            {!loading && salaries.map((s) => (
              <TableRow key={s.employeeId} hover>
                <TableCell>{s.employeeName}</TableCell>
                <TableCell>{s.departmentName || '—'}</TableCell>
                <TableCell>{inr(s.basicSalary)}</TableCell>
                <TableCell sx={{ color: '#2e7d32' }}>+{inr(s.bonus)}</TableCell>
                <TableCell sx={{ color: '#c0392b' }}>-{inr(s.deduction)}</TableCell>
                <TableCell sx={{ fontWeight: 700 }}>{inr(s.netPay)}</TableCell>
                <TableCell>
                  <Button size="small" variant="outlined" onClick={() => { setSlip(s); setSlipOpen(true) }}>
                    View Slip
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Box>

      <Dialog open={slipOpen} onClose={() => setSlipOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Employee Profile</DialogTitle>
        <DialogContent sx={{ p: 0 }}>
          {slip && (
            <Box>
              <Box sx={{ bgcolor: '#2f4a3c', color: '#fff', p: 2, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <Box>
                  <Typography fontSize={12} sx={{ opacity: 0.8 }}>{periodLabel(slip.payPeriod)}</Typography>
                  <Typography fontWeight={700}>{slip.employeeName}</Typography>
                </Box>
                <Typography variant="h5" fontWeight={700}>{inr(slip.netPay)}</Typography>
              </Box>
              <Box sx={{ p: 2.5 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 1 }}>
                  <Typography color="text.secondary">Basic Salary</Typography>
                  <Typography fontWeight={600}>{inr(slip.basicSalary)}</Typography>
                </Box>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 1 }}>
                  <Typography color="text.secondary">Performance Bonus</Typography>
                  <Typography fontWeight={600} sx={{ color: '#2e7d32' }}>+{inr(slip.bonus)}</Typography>
                </Box>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 1 }}>
                  <Typography color="text.secondary">PF Deduction (12%)</Typography>
                  <Typography fontWeight={600} sx={{ color: '#c0392b' }}>-{inr(slip.deduction)}</Typography>
                </Box>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 1, borderTop: '1px solid #eee', mt: 1 }}>
                  <Typography fontWeight={700}>Net Pay</Typography>
                  <Typography fontWeight={700}>{inr(slip.netPay)}</Typography>
                </Box>
              </Box>
            </Box>
          )}
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button fullWidth variant="outlined" onClick={() => setSlipOpen(false)}>Close</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={generatedOpen} onClose={() => setGeneratedOpen(false)}>
        <DialogTitle>This page says</DialogTitle>
        <DialogContent>
          <Typography>Payroll generated and notifications sent to all employees!</Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setGeneratedOpen(false)}>OK</Button>
        </DialogActions>
      </Dialog>
      <Snackbar
        open={snackbar.open}
        autoHideDuration={4000}
        onClose={() => setSnackbar({ ...snackbar, open: false })}
        anchorOrigin={{ vertical: 'top', horizontal: 'right' }}
      >
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
