import { useEffect, useState } from 'react'
import {
  Box, Typography, Button, Dialog, DialogTitle, DialogContent, DialogActions, TextField,
  CircularProgress, Snackbar, Alert
} from '@mui/material'
import DescriptionIcon from '@mui/icons-material/DescriptionOutlined'
import DownloadIcon from '@mui/icons-material/DownloadOutlined'
import VisibilityIcon from '@mui/icons-material/VisibilityOutlined'
import ShareIcon from '@mui/icons-material/ShareOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutline'
import {
  getPolicyDocuments, uploadPolicyDocument, downloadPolicyDocument,
  previewPolicyDocument, sharePolicyDocument, deletePolicyDocument
} from '../api/policyDocumentApi'
import { useAuth } from '../context/AuthContext'

const MANAGER_ROLES = ['ADMIN', 'HR']

function sizeLabel(kb) {
  if (kb == null) return '—'
  const n = Number(kb)
  return n >= 1024 ? `${(n / 1024).toFixed(1)} MB` : `${n.toFixed(0)} KB`
}

function dateLabel(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '—'
    : d.toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' })
}

export default function PolicyDocumentsPage() {
  const { user } = useAuth()
  const canManage = MANAGER_ROLES.includes(user?.role)

  const [docs, setDocs] = useState([])
  const [loading, setLoading] = useState(true)

  const [uploadOpen, setUploadOpen] = useState(false)
  const [form, setForm] = useState({ name: '', description: '', file: null })
  const [uploading, setUploading] = useState(false)

  const [deleteTarget, setDeleteTarget] = useState(null)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = async () => {
    setLoading(true)
    try {
      const { data } = await getPolicyDocuments()
      setDocs(data)
    } catch {
      notify('Failed to load documents')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const handleUpload = async () => {
    if (!form.name.trim()) { notify('Document name is required'); return }
    if (!form.file) { notify('Please choose a file (PDF, DOC or DOCX)'); return }
    setUploading(true)
    try {
      await uploadPolicyDocument(form)
      notify('Document uploaded', 'success')
      setUploadOpen(false)
      setForm({ name: '', description: '', file: null })
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Upload failed')
    } finally {
      setUploading(false)
    }
  }

  // Blob helpers — files require the JWT, so we fetch then hand the browser a blob URL.
  const triggerBlob = (blob, filename, download) => {
    const url = URL.createObjectURL(blob)
    if (download) {
      const a = document.createElement('a')
      a.href = url
      a.download = filename || 'document'
      document.body.appendChild(a)
      a.click()
      a.remove()
    } else {
      window.open(url, '_blank', 'noopener')
    }
    setTimeout(() => URL.revokeObjectURL(url), 60000)
  }

  const handleDownload = async (doc) => {
    try {
      const res = await downloadPolicyDocument(doc.documentId)
      triggerBlob(res.data, doc.fileName, true)
    } catch {
      notify('Could not download the document')
    }
  }

  const handlePreview = async (doc) => {
    try {
      const res = await previewPolicyDocument(doc.documentId)
      triggerBlob(res.data, doc.fileName, false)
    } catch {
      notify('Could not preview the document')
    }
  }

  const handleShare = async (doc) => {
    try {
      const { data } = await sharePolicyDocument(doc.documentId)
      try {
        await navigator.clipboard.writeText(data.shareUrl)
        notify('Shareable link copied to clipboard', 'success')
      } catch {
        // Clipboard blocked (e.g. non-secure context) — show the link so it can be copied.
        notify(`Share link: ${data.shareUrl}`, 'info')
      }
    } catch (err) {
      notify(err.response?.data?.message || 'Could not create a share link')
    }
  }

  const handleDelete = async () => {
    try {
      await deletePolicyDocument(deleteTarget.documentId)
      notify('Document deleted', 'success')
      setDocs((list) => list.filter((d) => d.documentId !== deleteTarget.documentId))
    } catch (err) {
      notify(err.response?.data?.message || 'Delete failed')
    } finally {
      setDeleteTarget(null)
    }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Policy Documents</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        HR policy PDFs and handbooks
      </Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        {canManage && (
          <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
            <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setUploadOpen(true)}>
              ● Upload Document
            </Button>
          </Box>
        )}

        {loading && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>
        )}

        {!loading && docs.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 5, textAlign: 'center' }}>
            No policy documents available.
          </Typography>
        )}

        {!loading && docs.map((d) => (
          <Box
            key={d.documentId}
            sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', p: 1.5, borderBottom: '1px solid #f0f0f0', gap: 2 }}
          >
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, minWidth: 0 }}>
              <DescriptionIcon sx={{ color: '#c0392b' }} />
              <Box sx={{ minWidth: 0 }}>
                <Typography fontWeight={600} fontSize={14} noWrap>{d.name}</Typography>
                {d.description && (
                  <Typography fontSize={12.5} color="text.secondary" noWrap>{d.description}</Typography>
                )}
                <Typography fontSize={12} color="text.secondary">
                  {sizeLabel(d.fileSizeKb)} · {d.uploadedByName || '—'} · {dateLabel(d.uploadedDate)}
                </Typography>
              </Box>
            </Box>
            <Box sx={{ display: 'flex', flexShrink: 0 }}>
              <Button size="small" startIcon={<VisibilityIcon />} onClick={() => handlePreview(d)}>Preview</Button>
              <Button size="small" startIcon={<DownloadIcon />} onClick={() => handleDownload(d)}>Download</Button>
              {canManage && (
                <>
                  <Button size="small" startIcon={<ShareIcon />} onClick={() => handleShare(d)}>Share</Button>
                  <Button size="small" color="error" startIcon={<DeleteIcon />} onClick={() => setDeleteTarget(d)}>Delete</Button>
                </>
              )}
            </Box>
          </Box>
        ))}
      </Box>

      {/* Upload dialog */}
      <Dialog open={uploadOpen} onClose={() => setUploadOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Upload Policy Document</DialogTitle>
        <DialogContent>
          <TextField
            label="Document Name" placeholder="e.g. Leave Policy Document" fullWidth margin="normal"
            value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })}
          />
          <TextField
            label="Description (optional)" fullWidth margin="normal" multiline rows={2}
            value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <Box sx={{ mt: 2 }}>
            <Button variant="outlined" component="label" fullWidth sx={{ py: 1.5 }}>
              {form.file ? form.file.name : 'Choose file (PDF, DOC, DOCX)'}
              <input
                hidden
                type="file"
                accept=".pdf,.doc,.docx"
                onChange={(e) => setForm({ ...form, file: e.target.files?.[0] || null })}
              />
            </Button>
          </Box>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setUploadOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleUpload} disabled={uploading}>
            {uploading ? 'Uploading…' : '↑ Upload Document'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Delete confirm */}
      <Dialog open={Boolean(deleteTarget)} onClose={() => setDeleteTarget(null)}>
        <DialogTitle>Delete document</DialogTitle>
        <DialogContent>
          <Typography>Delete "{deleteTarget?.name}"? This removes the file from the server and can't be undone.</Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setDeleteTarget(null)}>Cancel</Button>
          <Button variant="contained" color="error" onClick={handleDelete}>Delete</Button>
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={5000}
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
