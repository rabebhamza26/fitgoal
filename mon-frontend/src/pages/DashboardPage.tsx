import { useState } from 'react'
import { postJson } from '../services/api'
import './DashboardPage.css'

function DashboardPage({ name, role }: { name: string; role: string }) {
  const [logoutError, setLogoutError] = useState('')
  const [isLoggingOut, setIsLoggingOut] = useState(false)

  async function logout() {
    setIsLoggingOut(true)
    setLogoutError('')
    try {
      await postJson<void>('/auth/logout', {})
      window.location.replace('/connexion')
    } catch {
      setLogoutError('La déconnexion a échoué. Réessayez.')
      setIsLoggingOut(false)
    }
  }

  return (
    <main className="dashboard-page">
      <section className="dashboard-card">
        <span className="dashboard-brand">FIT<span>GOAL</span></span>
        <h1>Bienvenue, {name}</h1>
        <p>Votre session est vérifiée par le serveur.</p>
        <span className="dashboard-role">Compte {role.toLowerCase()}</span>
        {logoutError && <p className="dashboard-error" role="alert">{logoutError}</p>}
        <button type="button" onClick={() => void logout()} disabled={isLoggingOut}>
          {isLoggingOut ? 'Déconnexion…' : 'Se déconnecter'}
        </button>
      </section>
    </main>
  )
}

export default DashboardPage
