import { useEffect, useState, type ReactNode } from 'react'
import { getJson } from '../services/api'
import type { AuthUser } from '../types/auth'

function GuestGuard({ children }: { children: ReactNode }) {
  const forceLogin = new URLSearchParams(window.location.search).get('reauth') === '1'
  const [authenticated, setAuthenticated] = useState(false)
  const [checked, setChecked] = useState(forceLogin)

  useEffect(() => {
    if (forceLogin) return

    let active = true
    const controller = new AbortController()
    const timeoutId = window.setTimeout(() => controller.abort(), 10000)

    getJson<AuthUser>('/auth/me', { signal: controller.signal })
      .then((user) => {
        if (active) setAuthenticated(user.authenticated)
      })
      .catch(() => {
        if (active) setAuthenticated(false)
      })
      .finally(() => {
        if (active) setChecked(true)
        window.clearTimeout(timeoutId)
      })

    return () => {
      active = false
      window.clearTimeout(timeoutId)
      controller.abort()
    }
  }, [forceLogin])

  useEffect(() => {
    if (checked && authenticated) {
      window.location.replace('/dashboard')
    }
  }, [authenticated, checked])

  if (!checked || authenticated) {
    return (
      <main className="auth-guard-status" aria-live="polite">
        <p>{authenticated ? 'Redirection vers votre espace…' : 'Vérification de votre session…'}</p>
      </main>
    )
  }

  return children
}

export default GuestGuard
