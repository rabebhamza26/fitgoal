import { useState, type FormEvent } from 'react'
import { Dumbbell } from 'lucide-react'
import { postJson } from '../services/api'
import type { MessageResponse } from '../types/home'
import BackgroundBubbles from '../components/BackgroundBubbles'
import './InscriptionPage.css'

type AccountRole = 'client' | 'coach'

function InscriptionPage() {
  const [inviteToken] = useState(() => new URLSearchParams(window.location.search).get('invitation') ?? '')
  const [role, setRole] = useState<AccountRole>('client')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  async function submitRegistration(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorMessage('')
    setIsSubmitting(true)

    const formData = new FormData(event.currentTarget)
    const payload = {
      name: String(formData.get('name') ?? '').trim(),
      email: String(formData.get('email') ?? '').trim(),
      password: String(formData.get('password') ?? ''),
      role: role.toUpperCase(),
      specialties: String(formData.get('specialties') ?? '').trim(),
      credentials: String(formData.get('credentials') ?? '').trim(),
      inviteToken: inviteToken || null,
      age: formData.get('age') ? Number(formData.get('age')) : null,
      heightCm: formData.get('heightCm') ? Number(formData.get('heightCm')) : null,
      weightKg: formData.get('weightKg') ? Number(formData.get('weightKg')) : null,
      goals: String(formData.get('goals') ?? '').trim(),
      fitnessLevel: String(formData.get('fitnessLevel') ?? '').trim(),
    }

    try {
      const response = await postJson<MessageResponse>('/auth/register', payload)
      window.location.assign(`/connexion?message=${encodeURIComponent(response.message)}`)
    } catch {
      setErrorMessage('La création du compte est indisponible pour le moment. Réessayez plus tard.')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="registration-page">
      <div className="registration-image" aria-hidden="true" />
      <div className="registration-overlay" aria-hidden="true" />
      <BackgroundBubbles />

      <section className="registration-card" aria-labelledby="registration-title">
        <a className="registration-brand" href="/" aria-label="FitGoal, accueil">
          <span className="registration-brand-mark"><Dumbbell size={23} strokeWidth={2.5} aria-hidden="true" /></span>
          <span className="registration-brand-name">FIT<span>GOAL</span></span>
        </a>
        <h1 id="registration-title">Créer un compte</h1>
        <p className="registration-intro">
          Rejoignez FitGoal en tant que sportif ou en tant que coach.
        </p>

        {inviteToken && <p className="registration-invitation-note">Invitation de votre coach : créez un compte client avec l’adresse e-mail qui a reçu le lien.</p>}
        {!inviteToken && <div className="role-switch" role="group" aria-label="Type de compte">
          <button
            type="button"
            className={role === 'client' ? 'role-option role-option--active' : 'role-option'}
            aria-pressed={role === 'client'}
            onClick={() => setRole('client')}
          >
            Je suis client
          </button>
          <button
            type="button"
            className={role === 'coach' ? 'role-option role-option--active' : 'role-option'}
            aria-pressed={role === 'coach'}
            onClick={() => setRole('coach')}
          >
            Je suis coach
          </button>
        </div>}

        <form className="registration-form" onSubmit={submitRegistration}>
          <label htmlFor="registration-name">Nom complet</label>
          <input
            id="registration-name"
            name="name"
            type="text"
            placeholder="Votre nom"
            autoComplete="name"
            minLength={2}
            maxLength={100}
            required
          />

          <label htmlFor="registration-email">Adresse e-mail</label>
          <input
            id="registration-email"
            name="email"
            type="email"
            placeholder="vous@exemple.com"
            autoComplete="email"
            maxLength={254}
            required
          />

          <label htmlFor="registration-password">Mot de passe</label>
          <input
            id="registration-password"
            name="password"
            type="password"
            placeholder="8 caractères minimum"
            autoComplete="new-password"
            minLength={8}
            required
          />

          {role === 'coach' && (
            <div className="registration-coach-fields">
              <label htmlFor="registration-specialties">Spécialités</label>
              <input id="registration-specialties" name="specialties" type="text" maxLength={1000} placeholder="Ex. musculation, mobilité" />
              <label htmlFor="registration-credentials">Diplômes et certifications</label>
              <textarea id="registration-credentials" name="credentials" rows={3} maxLength={2000} placeholder="Présentez vos qualifications" />
              <p>Votre espace coach sera accessible dès la création de votre compte.</p>
            </div>
          )}

          {role === 'client' && (
            <div className="registration-coach-fields registration-client-fields">
              <label htmlFor="registration-age">Âge</label>
              <input id="registration-age" name="age" type="number" min={13} max={120} />
              <label htmlFor="registration-height">Taille (cm)</label>
              <input id="registration-height" name="heightCm" type="number" min={80} max={250} step="0.1" />
              <label htmlFor="registration-weight">Poids (kg)</label>
              <input id="registration-weight" name="weightKg" type="number" min={25} max={400} step="0.1" />
              <label htmlFor="registration-level">Niveau sportif</label>
              <select id="registration-level" name="fitnessLevel" defaultValue="">
                <option value="">Choisir plus tard</option><option>Débutant</option><option>Intermédiaire</option><option>Avancé</option>
              </select>
              <label htmlFor="registration-goals">Objectifs</label>
              <textarea id="registration-goals" name="goals" rows={2} maxLength={1000} placeholder="Ex. gagner en force, reprendre une activité" />
            </div>
          )}

          {errorMessage && (
            <p className="registration-error" role="alert">
              {errorMessage}
            </p>
          )}

          <button className="registration-submit" type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Création en cours…' : 'Créer mon compte'}
          </button>
        </form>

        <p className="registration-login">
          Déjà un compte ? <a href="/connexion">Se connecter</a>
        </p>
      </section>
    </main>
  )
}

export default InscriptionPage
