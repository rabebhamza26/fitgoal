import type { AdminOverview, AdminUserStatus } from '../types/admin'

interface AdminOverviewPanelProps {
  overview: AdminOverview | null
  isLoading: boolean
  errorMessage: string
  onRetry: () => void
  onOpenUsers: (status?: AdminUserStatus) => void
  canManageUsers: boolean
}

const roleLabels = {
  CLIENT: 'Clients',
  COACH: 'Coachs',
  ADMIN: 'Administrateurs',
} as const

const monthFormatter = new Intl.DateTimeFormat('fr-FR', { month: 'short', timeZone: 'UTC' })

function AdminOverviewPanel({
  overview,
  isLoading,
  errorMessage,
  onRetry,
  onOpenUsers,
  canManageUsers,
}: AdminOverviewPanelProps) {
  const maximumRegistrations = Math.max(
    1,
    ...(overview?.monthlyRegistrations.map((item) => item.count) ?? []),
  )

  return (
    <section className="admin-main admin-overview">
      <div className="admin-title-row">
        <div>
          <h1>Tableau de bord</h1>
        </div>
        <time className="admin-overview-date" dateTime={new Date().toISOString()}>
          {new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long' }).format(new Date())}
        </time>
      </div>

      {errorMessage && (
        <div className="admin-alert admin-alert--error" role="alert">
          <span>{errorMessage}</span>
          <button type="button" onClick={onRetry}>Réessayer</button>
        </div>
      )}

      <div className="admin-kpis">
        <article className="admin-kpi">
          <span>Utilisateurs</span>
          <strong>{isLoading ? '…' : overview?.totalUsers ?? '—'}</strong>
          <small>Comptes enregistrés</small>
        </article>
        <article className="admin-kpi">
          <span>Coachs actifs</span>
          <strong>{isLoading ? '…' : overview?.activeCoaches ?? '—'}</strong>
          <small>Comptes validés</small>
        </article>
        <article className="admin-kpi">
          <span>Inscriptions du mois</span>
          <strong>{isLoading ? '…' : overview?.monthlyRegistrations.at(-1)?.count ?? '—'}</strong>
          <small>Nouveaux comptes</small>
        </article>
        <button
          type="button"
          className="admin-kpi admin-kpi--action"
          disabled={!canManageUsers}
          onClick={() => onOpenUsers('PENDING')}
        >
          <span>Demandes coach</span>
          <strong>{isLoading ? '…' : overview?.pendingCoachRequests ?? '—'}</strong>
          <small>En attente · Ouvrir la liste →</small>
        </button>
      </div>

      <div className="admin-overview-grid">
        <section className="admin-panel admin-registration-panel">
          <div className="admin-panel-heading">
            <div>
              <h2>Inscriptions</h2>
              <p>Évolution sur les 12 derniers mois</p>
            </div>
            <span className="admin-chart-legend"><i /> Nouveaux comptes</span>
          </div>
          {isLoading ? (
            <p className="admin-panel-empty">Chargement des statistiques…</p>
          ) : overview ? (
            <div className="admin-registration-chart" role="img" aria-label="Inscriptions mensuelles sur les douze derniers mois">
              {overview.monthlyRegistrations.map((item) => {
                const monthDate = new Date(Date.UTC(item.year, item.month - 1, 1))
                const height = item.count === 0 ? 2 : Math.max(8, item.count / maximumRegistrations * 100)
                return (
                  <div className="admin-chart-column" key={`${item.year}-${item.month}`} title={`${item.count} inscription(s)`}>
                    <span className="admin-chart-value">{item.count || ''}</span>
                    <div className="admin-chart-bar-wrap">
                      <span className="admin-chart-bar" style={{ height: `${height}%` }} />
                    </div>
                    <span className="admin-chart-month">{monthFormatter.format(monthDate).replace('.', '')}</span>
                  </div>
                )
              })}
            </div>
          ) : <p className="admin-panel-empty">Les statistiques ne sont pas disponibles.</p>}
        </section>

        <section className="admin-panel admin-todo-panel">
          <div className="admin-panel-heading">
            <div>
              <h2>À traiter</h2>
              <p>Actions administratives prioritaires</p>
            </div>
          </div>
          <button type="button" className="admin-todo-item" disabled={!canManageUsers} onClick={() => onOpenUsers('PENDING')}>
            <span>Demandes coach en attente</span>
            <strong>{overview?.pendingCoachRequests ?? '—'}</strong>
          </button>
          <button type="button" className="admin-todo-item" disabled={!canManageUsers} onClick={() => onOpenUsers('SUSPENDED')}>
            <span>Comptes suspendus</span>
            <strong>{overview?.suspendedUsers ?? '—'}</strong>
          </button>
          <button type="button" className="admin-todo-item" disabled={!canManageUsers} onClick={() => onOpenUsers()}>
            <span>Gestion des utilisateurs</span>
            <strong>→</strong>
          </button>
        </section>

        <section className="admin-panel admin-distribution-panel">
          <div className="admin-panel-heading">
            <div>
              <h2>Répartition par rôle</h2>
              <p>Distribution des comptes enregistrés</p>
            </div>
          </div>
          <div className="admin-role-bars">
            {overview?.roleDistribution.map((item) => {
              const share = overview.totalUsers ? item.count / overview.totalUsers * 100 : 0
              return (
                <div className="admin-role-row" key={item.role}>
                  <div><span>{roleLabels[item.role]}</span><strong>{item.count}</strong></div>
                  <span className={`admin-role-bar admin-role-bar--${item.role.toLowerCase()}`}>
                    <i style={{ width: `${share}%` }} />
                  </span>
                </div>
              )
            })}
          </div>
        </section>

        <section className="admin-panel admin-recent-panel">
          <div className="admin-panel-heading">
            <div>
              <h2>Inscriptions récentes</h2>
              <p>Derniers comptes créés</p>
            </div>
            <button type="button" className="admin-panel-link" disabled={!canManageUsers} onClick={() => onOpenUsers()}>
              Voir tous les utilisateurs
            </button>
          </div>
          {overview?.recentUsers.length ? (
            <ul className="admin-recent-list">
              {overview.recentUsers.map((user) => (
                <li key={user.id}>
                  <span>
                    <strong>{user.name}</strong>
                    <small>{user.role} · {user.email}</small>
                  </span>
                  <time dateTime={user.createdAt}>
                    {new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' }).format(new Date(user.createdAt))}
                  </time>
                </li>
              ))}
            </ul>
          ) : (
            <p className="admin-panel-empty">{isLoading ? 'Chargement…' : 'Aucune inscription récente.'}</p>
          )}
        </section>
      </div>
    </section>
  )
}

export default AdminOverviewPanel
