import { useState, type FormEvent } from 'react'
import { Dumbbell } from 'lucide-react'
import { ApiError, getJson, postJson } from '../services/api'
import type { AuthUser } from '../types/auth'
import BackgroundBubbles from '../components/BackgroundBubbles'
import './ConnexionPage.css'

function ConnexionPage() {
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState(() => {
    const params = new URLSearchParams(window.location.search)
    return params.get('reauth') === '1' ? params.get('message') ?? '' : ''
  })
  const [successMessage, setSuccessMessage] = useState(() => {
    const params = new URLSearchParams(window.location.search)
    return params.get('reauth') === '1' ? '' : params.get('message') ?? ''
  })

  async function submitLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorMessage('')
    setSuccessMessage('')
    setIsSubmitting(true)

    const formData = new FormData(event.currentTarget)
    const payload = {
      email: String(formData.get('email') ?? '').trim(),
      password: String(formData.get('password') ?? ''),
      rememberMe: formData.get('rememberMe') === 'on',
    }

    let loginSucceeded = false
    try {
      await postJson<AuthUser>('/auth/login', payload)
      loginSucceeded = true
      const session = await getJson<AuthUser>('/auth/me')
      if (!session.authenticated) {
        throw new ApiError('La session n’a pas été créée. Vérifiez le cookie de connexion et la configuration du backend.', 401)
      }
      window.location.assign('/dashboard')
    } catch (error: unknown) {
      if (loginSucceeded && error instanceof ApiError && error.status === 401) {
        setErrorMessage(error.message || 'Connexion acceptée, mais session introuvable. Vérifiez que le backend et le proxy sont démarrés, puis réessayez.')
      } else if (error instanceof ApiError && error.status === 401) {
        setErrorMessage('Adresse e-mail ou mot de passe incorrect. Vérifiez vos identifiants puis réessayez.')
      } else if (error instanceof ApiError && error.status === 403) {
        setErrorMessage(error.message || 'Votre compte ne peut pas se connecter. Il est peut-être en attente de validation ou suspendu.')
      } else {
        setErrorMessage('Connexion impossible pour le moment. Vérifiez vos identifiants ou réessayez plus tard.')
      }
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="login-page">
      <div className="login-image" aria-hidden="true" />
      <div className="login-overlay" aria-hidden="true" />
      <BackgroundBubbles />

      <section className="login-card" aria-labelledby="login-title">
        <a className="login-brand" href="/" aria-label="FitGoal, accueil">
          <span className="login-brand-mark"><Dumbbell size={23} strokeWidth={2.5} aria-hidden="true" /></span>
          <span className="login-brand-name">FIT<span>GOAL</span></span>
        </a>
        <h1 id="login-title">Content de vous revoir</h1>
        <p className="login-intro">
          Connectez-vous à votre espace client, coach ou administrateur.
        </p>

        <form className="login-form" onSubmit={submitLogin}>
          <label htmlFor="login-email">Adresse e-mail</label>
          <input
            id="login-email"
            name="email"
            type="email"
            placeholder="vous@exemple.com"
            autoComplete="email"
            maxLength={254}
            required
          />

          <label htmlFor="login-password">Mot de passe</label>
          <input
            id="login-password"
            name="password"
            type="password"
            placeholder="••••••••"
            autoComplete="current-password"
            required
          />

          <div className="login-options">
            <label className="remember-option" htmlFor="remember-me">
              <input id="remember-me" name="rememberMe" type="checkbox" />
              <span>Se souvenir de moi</span>
            </label>
            <a href="/mot-de-passe-oublie">Mot de passe oublié ?</a>
          </div>

          {errorMessage && <p className="login-message login-message--error" role="alert">{errorMessage}</p>}
          {successMessage && <p className="login-message" role="status">{successMessage}</p>}

          <button className="login-submit" type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Connexion en cours…' : 'Se connecter'}
          </button>
        </form>

        <p className="login-register">
          Pas encore de compte ? <a href="/inscription">Créer un compte</a>
        </p>
      </section>
    </main>
  )
}

export default ConnexionPage
