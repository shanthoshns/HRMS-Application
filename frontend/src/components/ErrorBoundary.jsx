import { Component } from 'react'
import { Box, Typography, Button } from '@mui/material'

/**
 * Catches render/runtime errors in the subtree it wraps and shows a fallback instead of
 * letting the whole React tree unmount (which is what produced the blank-white-screen that
 * persisted across navigation). The rest of the app — sidebar, navigation — stays alive,
 * and moving to another route clears the error via the `resetKey` prop.
 */
export default class ErrorBoundary extends Component {
  constructor(props) {
    super(props)
    this.state = { hasError: false, error: null }
  }

  static getDerivedStateFromError(error) {
    return { hasError: true, error }
  }

  componentDidCatch(error, info) {
    // Surface it for debugging — we contain the error, we don't suppress it.
    console.error('ErrorBoundary caught an error:', error, info)
  }

  componentDidUpdate(prevProps) {
    // When the route changes, resetKey changes — recover automatically.
    if (this.state.hasError && prevProps.resetKey !== this.props.resetKey) {
      this.setState({ hasError: false, error: null })
    }
  }

  handleReset = () => this.setState({ hasError: false, error: null })

  render() {
    if (this.state.hasError) {
      return (
        <Box sx={{ p: 4, textAlign: 'center' }}>
          <Typography variant="h6" fontWeight={700} sx={{ mb: 1 }}>
            Something went wrong on this page
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            {this.state.error?.message || 'An unexpected error occurred.'}
          </Typography>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={this.handleReset}>
            Try again
          </Button>
          <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 2 }}>
            You can also navigate to another page from the menu — it will work normally.
          </Typography>
        </Box>
      )
    }
    return this.props.children
  }
}
