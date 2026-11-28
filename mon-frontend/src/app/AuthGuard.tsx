import { useEffect, useState, type ReactNode } from 'react'
import { getJson, ApiError } from '../services/api'
import type { AuthUser } from '../types/auth'

type AuthState =
  | { status: 'loading' }
  | { status: 'authenticated'; user: AuthUser }
  | { status: 'unauthenticated' }
  | { status: 'error' }

function AuthGuard({ children }: { children: (user: AuthUser) => ReactNode }) {
  const [auth, setAuth] = useState<AuthState>({ status: 'loading' })
  const [retryCount, setRetryCount] = useState(0)

  useEffect(() => {
    let active = true
    const controller = new AbortController()
    const timeoutId = window.setTimeout(() => controller.abort(), 10000)
    setAuth({ status: 'loading' })

    getJson<AuthUser>('/auth/me', { signal: controller.signal })
      .then((user) => {
        if (!active) return
        if (!user.authenticated) setAuth({ status: 'unauthenticated' })
        else setAuth({ status: 'authenticated', user })
      })
      .catch((error: unknown) => {
        if (!active) return
        if (error instanceof ApiError && error.status === 401) {
          setAuth({ status: 'unauthenticated' })
        } else {
          setAuth({ status: 'error' })
        }
      })
      .finally(() => window.clearTimeout(timeoutId))

    return () => {
      active = false
      window.clearTimeout(timeoutId)
      controller.abort()
    }
  }, [retryCount])

  useEffect(() => {
    if (auth.status === 'unauthenticated') {
      window.location.replace('/connexion')
    }
  }, [auth.status])

  if (auth.status === 'loading' || auth.status === 'unauthenticated') {
    return (
      <main className="auth-guard-status" aria-live="polite">
        <p>{auth.status === 'loading' ? 'Vérification de votre session…' : 'Redirection vers la connexion…'}</p>
      </main>
    )
  }

  if (auth.status === 'error') {
    return (
      <main className="auth-guard-status" role="alert">
        <p>Le serveur ne répond pas ou la vérification de session a échoué. Vérifiez que le backend tourne sur le port 8083, puis réessayez.</p>
        <button type="button" onClick={() => setRetryCount((count) => count + 1)}>Réessayer</button>
      </main>
    )
  }

  return children(auth.user)
}

export default AuthGuard
