import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { BarChart3, Bell, Bot, CreditCard, Dumbbell, Download, Home, LayoutDashboard, LogOut, Plus, Search, ShieldAlert, ShieldCheck, Users, X } from 'lucide-react'
import { ApiError, deleteJson, getJson, patchJson, postJson, putJson } from '../services/api'
import type { AdminOverview, AdminRole, AdminUser, AdminUserDetail, AdminUserPage, AdminUserStatus } from '../types/admin'
import AdminOverviewPanel from './AdminOverviewPanel'
import AdminModerationPanel from './AdminModerationPanel'
import AdminBillingPanel from './AdminBillingPanel'
import AdminAnalyticsPanel from './AdminAnalyticsPanel'
import AdminAiPanel from './AdminAiPanel'
import AdminHomePanel from './AdminHomePanel'
import { confirmAlert, promptAlert } from '../utils/sweetAlert'
import { useScrollReveal } from '../hooks/useScrollReveal'
import './AdminDashboardPage.css'

const pageSize = 20
type AdminSection = 'overview' | 'home' | 'users' | 'moderation' | 'billing' | 'analytics' | 'ai'
const sectionPermissions: Record<AdminSection, string> = {
  overview: 'analytics:read', home: 'home:manage', users: 'users:manage', moderation: 'moderation:manage',
  billing: 'billing:manage', analytics: 'analytics:read', ai: 'ai:manage',
}
const sectionOrder: AdminSection[] = ['overview', 'home', 'users', 'moderation', 'billing', 'analytics', 'ai']
function firstAccessibleSection(permissions: string[]): AdminSection {
  return sectionOrder.find((section) => permissions.includes('ROLE_ADMIN') || permissions.includes(sectionPermissions[section])) ?? 'overview'
}

function getErrorMessage(error: unknown) {
  if (error instanceof ApiError && error.status === 401) {
    return 'Votre session a expiré. Reconnectez-vous.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Vous ne disposez pas des droits administrateur requis.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Cette action est impossible : elle pourrait supprimer le dernier administrateur actif ou sauter une étape de validation.'
  }
  if (error instanceof ApiError && error.status >= 400 && error.status < 500) {
    return 'La demande est invalide. Vérifiez les filtres ou l’action sélectionnée.'
  }
  return 'Impossible de communiquer avec le serveur. Vérifiez le backend et réessayez.'
}

function formatDate(value: string) {
  return new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' }).format(new Date(value))
}

function statusLabel(status: AdminUserStatus) {
  const labels: Record<AdminUserStatus, string> = {
    ACTIVE: 'Actif',
    PENDING: 'En attente',
    SUSPENDED: 'Suspendu',
    REJECTED: 'Refusé',
  }
  return labels[status]
}

type RegistrationPeriod = 'ALL' | 'TODAY' | 'LAST_7_DAYS' | 'LAST_30_DAYS' | 'THIS_YEAR' | 'CUSTOM'

function toLocalDateInputValue(date: Date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function AdminDashboardPage({ name, permissions }: { name: string; permissions: string[] }) {
  const revealRef = useScrollReveal<HTMLElement>('.admin-kpi, .admin-panel, .admin-user-stat, .admin-moderation-stats article, .admin-billing-kpis article, .admin-analytics-panel, .admin-users-card')
  const [activeSection, setActiveSection] = useState<AdminSection>(() => firstAccessibleSection(permissions))
  // ROLE_ADMIN is the backend's global-admin authority and grants access to every admin route.
  const hasSectionAccess = (section: AdminSection) => permissions.includes('ROLE_ADMIN') || permissions.includes(sectionPermissions[section])
  const accessibleSections = sectionOrder.filter(hasSectionAccess)
  const [overview, setOverview] = useState<AdminOverview | null>(null)
  const [isOverviewLoading, setIsOverviewLoading] = useState(true)
  const [overviewError, setOverviewError] = useState('')
  const [usersPage, setUsersPage] = useState<AdminUserPage | null>(null)
  const [search, setSearch] = useState('')
  const [debouncedSearch, setDebouncedSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [createdFrom, setCreatedFrom] = useState('')
  const [createdTo, setCreatedTo] = useState('')
  const [registrationPeriod, setRegistrationPeriod] = useState<RegistrationPeriod>('ALL')
  const [includeArchived, setIncludeArchived] = useState(false)
  const [page, setPage] = useState(0)
  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [notice, setNotice] = useState('')
  const [activeAction, setActiveAction] = useState<number | null>(null)
  const [userDetail, setUserDetail] = useState<AdminUserDetail | null>(null)
  const [isCreateUserOpen, setIsCreateUserOpen] = useState(false)
  const [isCreatingUser, setIsCreatingUser] = useState(false)
  const [createUserError, setCreateUserError] = useState('')
  const createUserDialogRef = useRef<HTMLDivElement>(null)
  const [newUser, setNewUser] = useState({ name: '', email: '', phone: '', password: '', role: 'CLIENT' as AdminRole })
  const [resetPassword, setResetPassword] = useState('')

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedSearch(search), 250)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    if (!isCreateUserOpen) return

    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    createUserDialogRef.current?.querySelector<HTMLInputElement>('input')?.focus()

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape' && !isCreatingUser) setIsCreateUserOpen(false)
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [isCreateUserOpen, isCreatingUser])

  useEffect(() => {
    if (!userDetail) return

    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') setUserDetail(null)
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [userDetail])

  const loadOverview = useCallback(async () => {
    setIsOverviewLoading(true)
    setOverviewError('')
    try {
      setOverview(await getJson<AdminOverview>('/admin/overview'))
    } catch (error: unknown) {
      setOverviewError(getErrorMessage(error))
    } finally {
      setIsOverviewLoading(false)
    }
  }, [])

  const loadUsers = useCallback(async () => {
    setIsLoading(true)
    setErrorMessage('')
    const params = new URLSearchParams({ page: String(page), size: String(pageSize) })
    if (debouncedSearch.trim()) params.set('search', debouncedSearch.trim())
    if (roleFilter) params.set('role', roleFilter)
    if (statusFilter) params.set('status', statusFilter)
    if (createdFrom) params.set('createdFrom', createdFrom)
    if (createdTo) params.set('createdTo', createdTo)
    if (includeArchived) params.set('includeArchived', 'true')

    try {
      const result = await getJson<AdminUserPage>(`/admin/users?${params.toString()}`)
      setUsersPage(result)
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setIsLoading(false)
    }
  }, [createdFrom, createdTo, debouncedSearch, includeArchived, page, roleFilter, statusFilter])

  useEffect(() => {
    if (hasSectionAccess('overview') && activeSection === 'overview') void loadOverview()
  }, [activeSection, loadOverview, permissions])

  useEffect(() => {
    if (hasSectionAccess('users') && activeSection === 'users') void loadUsers()
  }, [activeSection, loadUsers, permissions])

  async function logout() {
    try {
      await postJson<void>('/auth/logout', {})
      window.location.replace('/connexion')
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    }
  }

  function submitFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setNotice('')
  }

  function openUsers(status?: AdminUserStatus) {
    setSearch('')
    setRoleFilter('')
    setStatusFilter(status ?? '')
    setCreatedFrom('')
    setCreatedTo('')
    setRegistrationPeriod('ALL')
    setIncludeArchived(false)
    setPage(0)
    setUserDetail(null)
    setActiveSection('users')
  }

  function changeRegistrationPeriod(period: RegistrationPeriod) {
    setRegistrationPeriod(period)
    if (period === 'CUSTOM') return
    if (period === 'ALL') {
      setCreatedFrom('')
      setCreatedTo('')
      return
    }

    const today = new Date()
    const start = new Date(today.getFullYear(), today.getMonth(), today.getDate())
    if (period === 'LAST_7_DAYS') start.setDate(start.getDate() - 6)
    if (period === 'LAST_30_DAYS') start.setDate(start.getDate() - 29)
    if (period === 'THIS_YEAR') start.setMonth(0, 1)
    setCreatedFrom(toLocalDateInputValue(start))
    setCreatedTo(toLocalDateInputValue(today))
    setPage(0)
  }

  async function createUser(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setCreateUserError('')
    setNotice('')
    setIsCreatingUser(true)
    try {
      await postJson<AdminUser>('/admin/users', newUser)
      setNotice('Le compte a été créé. Le mot de passe provisoire doit être transmis de manière sécurisée.')
      setNewUser({ name: '', email: '', phone: '', password: '', role: 'CLIENT' })
      setIsCreateUserOpen(false)
      setPage(0)
      await Promise.all([loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setCreateUserError(getErrorMessage(error))
    } finally {
      setIsCreatingUser(false)
    }
  }

  async function openUserDetails(user: AdminUser) {
    setActiveAction(user.id)
    setErrorMessage('')
    try {
      setUserDetail(await getJson<AdminUserDetail>(`/admin/users/${user.id}`))
      setResetPassword('')
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function updateUserDetails(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!userDetail) return
    setActiveAction(userDetail.user.id)
    setErrorMessage('')
    setNotice('')
    const form = new FormData(event.currentTarget)
    try {
      await putJson<AdminUser>(`/admin/users/${userDetail.user.id}`, {
        name: form.get('name'),
        email: form.get('email'),
        phone: form.get('phone') || null,
      })
      setNotice('Les informations du compte ont été mises à jour.')
      await Promise.all([openUserDetails(userDetail.user), loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function submitPasswordReset(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!userDetail) return
    setActiveAction(userDetail.user.id)
    setErrorMessage('')
    setNotice('')
    try {
      await patchJson<void>(`/admin/users/${userDetail.user.id}/password`, { password: resetPassword })
      setResetPassword('')
      setNotice('Le mot de passe a été réinitialisé.')
      await openUserDetails(userDetail.user)
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function changeArchiveState(user: AdminUser) {
    const action = user.archived ? 'restaurer' : 'archiver'
    if (!(await confirmAlert({ title: `Confirmer : ${action} le compte de ${user.name} ?` }))) return
    setActiveAction(user.id)
    setErrorMessage('')
    setNotice('')
    try {
      await patchJson<AdminUser>(`/admin/users/${user.id}/${user.archived ? 'restore' : 'archive'}`, {})
      setUserDetail(null)
      setNotice(user.archived ? 'Le compte a été restauré.' : 'Le compte a été archivé.')
      await Promise.all([loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function permanentlyDeleteUser(user: AdminUser) {
    if (!(await confirmAlert({ title: `Supprimer définitivement le compte de ${user.name} ? Cette action est irréversible.` }))) return
    setActiveAction(user.id)
    setErrorMessage('')
    try {
      await deleteJson<void>(`/admin/users/${user.id}`)
      setUserDetail(null)
      setNotice('Le compte a été supprimé définitivement.')
      await Promise.all([loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function exportUsers() {
    const params = new URLSearchParams()
    if (search.trim()) params.set('search', search.trim())
    if (roleFilter) params.set('role', roleFilter)
    if (statusFilter) params.set('status', statusFilter)
    if (createdFrom) params.set('createdFrom', createdFrom)
    if (createdTo) params.set('createdTo', createdTo)
    if (includeArchived) params.set('includeArchived', 'true')
    setErrorMessage('')
    try {
      const response = await fetch(`/api/admin/users/export?${params.toString()}`, { credentials: 'include' })
      if (!response.ok) throw new ApiError(`Export failed (${response.status})`, response.status)
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = 'fitgoal-users.csv'
      link.click()
      URL.revokeObjectURL(url)
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    }
  }

  async function updateRole(user: AdminUser, role: AdminRole) {
    setActiveAction(user.id)
    setErrorMessage('')
    setNotice('')
    try {
      await patchJson<AdminUser>(`/admin/users/${user.id}/role`, { role })
      setNotice(`Le rôle de ${user.name} a été mis à jour.`)
      await Promise.all([loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  async function updateStatus(user: AdminUser, status: AdminUserStatus) {
    const reason = status === 'REJECTED'
      ? await promptAlert({ title: `Motif du refus de la demande de ${user.name} ?`, input: 'textarea', inputLabel: 'Motif du refus', inputValidator: (value) => value.trim() ? null : 'Le motif est obligatoire.' })
      : undefined
    if (status === 'REJECTED' && !reason) return
    setActiveAction(user.id)
    setErrorMessage('')
    setNotice('')
    try {
      await patchJson<AdminUser>(`/admin/users/${user.id}/status`, { status, reason })
      setNotice(status === 'ACTIVE' && user.status === 'PENDING'
        ? `La demande coach de ${user.name} a été validée.`
        : `Le statut de ${user.name} a été mis à jour.`)
      await Promise.all([loadUsers(), loadOverview()])
    } catch (error: unknown) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setActiveAction(null)
    }
  }

  const users = usersPage?.content ?? []
  const headerTitle: Record<AdminSection, string> = {
    home: 'Page d’accueil',
    overview: 'Tableau de bord', users: 'Utilisateurs', moderation: 'Modération',
    billing: 'Abonnements', analytics: 'Statistiques', ai: 'Configuration IA',
  }

  return (
    <main ref={revealRef} className="admin-page animate-page-enter min-h-screen bg-white text-[#10251f]">
      <header className="admin-header sticky top-0 z-20 border-t-2 border-[#0d382d] bg-white shadow-sm">
        <a className="admin-brand" href="/" aria-label="FitGoal, accueil">
          <span className="admin-brand-icon"><Dumbbell size={17} strokeWidth={2.6} aria-hidden="true" /></span>
          <span className="admin-brand-word">FIT<span>GOAL</span></span>
        </a>
        <h1 className="admin-header-title">{headerTitle[activeSection]}</h1>
        <div className="admin-header-tools">
          {hasSectionAccess('users') && activeSection === 'users' && (
            <label className="admin-header-search">
              <Search size={17} aria-hidden="true" />
              <input
                type="search"
                aria-label="Rechercher un utilisateur"
                value={search}
                onChange={(event) => { setSearch(event.target.value); setPage(0) }}
                placeholder="Rechercher..."
              />
            </label>
          )}
          {hasSectionAccess('users') && <button
            type="button"
            className="admin-notification-button"
            aria-label="Voir les demandes coach en attente"
            title="Demandes coach en attente"
            onClick={() => openUsers('PENDING')}
          >
            <Bell size={19} aria-hidden="true" />
            {overview?.pendingCoachRequests ? <span className="admin-notification-count">{overview.pendingCoachRequests}</span> : null}
          </button>}
          <div className="admin-profile">
            <span className="admin-avatar" aria-hidden="true">{name.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase()}</span>
            <span className="admin-profile-copy"><strong>{name}</strong><small><ShieldCheck size={12} /> Administrateur</small></span>
          </div>
        </div>
      </header>

      <div className="admin-content mx-auto w-full max-w-[1440px]">

        <aside className="admin-sidebar bg-[#0d382d] text-white" aria-label="Navigation administrateur">
          {hasSectionAccess('overview') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'overview' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('overview')}>
            <LayoutDashboard size={16} aria-hidden="true" /><span>Tableau de bord</span>
          </button>}
          {hasSectionAccess('home') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'home' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('home')}>
            <Home size={16} aria-hidden="true" /><span>Page d’accueil</span>
          </button>}
          {hasSectionAccess('users') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'users' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('users')}>
            <Users size={16} aria-hidden="true" /><span>Utilisateurs</span>
            {overview?.pendingCoachRequests ? <span className="admin-sidebar-badge" aria-label={`${overview.pendingCoachRequests} demandes coach en attente`}>{overview.pendingCoachRequests}</span> : null}
          </button>}
          {hasSectionAccess('moderation') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'moderation' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('moderation')}>
            <ShieldAlert size={16} aria-hidden="true" /><span>Modération</span>
          </button>}
          {hasSectionAccess('billing') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'billing' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('billing')}>
            <CreditCard size={16} aria-hidden="true" /><span>Abonnements</span>
          </button>}
          {hasSectionAccess('analytics') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'analytics' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('analytics')}>
            <BarChart3 size={16} aria-hidden="true" /><span>Statistiques</span>
          </button>}
          {hasSectionAccess('ai') && <button type="button" className={`admin-nav-link flex items-center gap-3 rounded-lg px-3 py-2.5 text-white transition-colors hover:bg-[#164b3b]${activeSection === 'ai' ? ' admin-nav-link--active bg-[#245544] text-white' : ''}`} onClick={() => setActiveSection('ai')}>
            <Bot size={16} aria-hidden="true" /><span>Configuration IA</span>
          </button>}
          <button type="button" className="admin-nav-link admin-sidebar-logout" onClick={() => void logout()}>
            <LogOut size={16} aria-hidden="true" /><span>Déconnexion</span>
          </button>
        </aside>

        {accessibleSections.length === 0 ? <section className="admin-main"><div className="admin-alert admin-alert--error">Aucun module administratif ne vous est attribué. Contactez un administrateur principal.</div></section> : activeSection === 'home' ? <AdminHomePanel /> : activeSection === 'overview' ? (
          <AdminOverviewPanel
            overview={overview}
            isLoading={isOverviewLoading}
            errorMessage={overviewError}
            onRetry={() => void loadOverview()}
            onOpenUsers={openUsers}
            canManageUsers={hasSectionAccess('users')}
          />
        ) : activeSection === 'moderation' ? <AdminModerationPanel /> : activeSection === 'billing' ? <AdminBillingPanel /> : activeSection === 'analytics' ? <AdminAnalyticsPanel /> : activeSection === 'ai' ? <AdminAiPanel /> : <section className="admin-main admin-users-main" id="utilisateurs">
          <div className="admin-users-card-header">
            <div className="admin-users-card-title">
              <Users size={17} aria-hidden="true" />
              <h2>Gestion des utilisateurs</h2>
              <span className="admin-users-count">{usersPage?.totalElements ?? '—'} comptes</span>
            </div>
            <div className="admin-users-card-actions">
              <button type="button" className="admin-export-button" onClick={() => void exportUsers()}>
                <Download size={14} aria-hidden="true" /> Exporter CSV
              </button>
              <button
                type="button"
                className="admin-create-button"
                aria-haspopup="dialog"
                aria-expanded={isCreateUserOpen}
                onClick={() => {
                  setCreateUserError('')
                  setIsCreateUserOpen((open) => !open)
                }}
              >
                <Plus size={15} aria-hidden="true" /> {isCreateUserOpen ? 'Fermer' : 'Créer un compte'}
              </button>
            </div>
          </div>
          <div className="admin-user-statistics" aria-label="Statistiques des utilisateurs">
            <article className="admin-user-stat">
              <span>En attente de validation</span>
              <strong>{isOverviewLoading ? '…' : overview?.pendingUsers ?? '—'}</strong>
            </article>
            <article className="admin-user-stat">
              <span>Comptes actifs</span>
              <strong>{isOverviewLoading ? '…' : overview?.activeUsers ?? '—'}</strong>
            </article>
            <article className="admin-user-stat">
              <span>Comptes suspendus</span>
              <strong>{isOverviewLoading ? '…' : overview?.suspendedUsers ?? '—'}</strong>
            </article>
          </div>
          <div className="admin-users-card">
          <form className="admin-filters" onSubmit={submitFilters}>
            <label className="admin-filter-search">
              <span className="sr-only">Rechercher un utilisateur</span>
              <Search size={15} aria-hidden="true" />
              <input
                type="search"
                value={search}
                onChange={(event) => { setSearch(event.target.value); setPage(0) }}
                placeholder="Nom, e-mail, ID..."
              />
            </label>
            <label>
              <span className="sr-only">Filtrer par rôle</span>
              <select value={roleFilter} onChange={(event) => { setRoleFilter(event.target.value); setPage(0) }}>
                <option value="">Tous les rôles</option>
                <option value="CLIENT">Client</option>
                <option value="COACH">Coach</option>
                <option value="ADMIN">Admin</option>
              </select>
            </label>
            <label>
              <span className="sr-only">Filtrer par statut</span>
              <select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPage(0) }}>
                <option value="">Tous les statuts</option>
                <option value="ACTIVE">Actif</option>
                <option value="PENDING">En attente</option>
                <option value="SUSPENDED">Suspendu</option>
                <option value="REJECTED">Refusé</option>
              </select>
            </label>
            <label>
              <span className="sr-only">Période d’inscription</span>
              <select
                value={registrationPeriod}
                onChange={(event) => changeRegistrationPeriod(event.target.value as RegistrationPeriod)}
              >
                <option value="ALL">Toutes les dates</option>
                <option value="TODAY">Aujourd’hui</option>
                <option value="LAST_7_DAYS">7 derniers jours</option>
                <option value="LAST_30_DAYS">30 derniers jours</option>
                <option value="THIS_YEAR">Cette année</option>
                <option value="CUSTOM">Personnalisé</option>
              </select>
            </label>
            {registrationPeriod === 'CUSTOM' && (
              <>
                <label>
                  <span className="sr-only">Inscription depuis</span>
                  <input aria-label="Inscription depuis" type="date" value={createdFrom} onChange={(event) => { setCreatedFrom(event.target.value); setPage(0) }} />
                </label>
                <label>
                  <span className="sr-only">Inscription jusqu’au</span>
                  <input aria-label="Inscription jusqu’au" type="date" value={createdTo} onChange={(event) => { setCreatedTo(event.target.value); setPage(0) }} />
                </label>
              </>
            )}
            <label className="admin-archived-filter">
              <input type="checkbox" checked={includeArchived} onChange={(event) => setIncludeArchived(event.target.checked)} />
              <span>Inclure les comptes archivés</span>
            </label>
          </form>

          {errorMessage && (
            <div className="admin-alert admin-alert--error" role="alert">
              <span>{errorMessage}</span>
              <button type="button" onClick={() => void loadUsers()}>Réessayer</button>
            </div>
          )}
          {notice && <p className="admin-alert admin-alert--success" role="status">{notice}</p>}

          {userDetail && (
            <div
              className="admin-user-detail-backdrop"
              role="presentation"
              onMouseDown={(event) => {
                if (event.target === event.currentTarget) setUserDetail(null)
              }}
            >
            <section className="admin-user-detail" role="dialog" aria-modal="true" aria-labelledby="user-detail-title">
              <div className="admin-user-detail-heading">
                <div><h2 id="user-detail-title">Fiche utilisateur</h2><p>{userDetail.user.name} · #{userDetail.user.id}</p></div>
                <button type="button" onClick={() => setUserDetail(null)}>Fermer</button>
              </div>
              {userDetail.user.archived ? (
                <p>Ce compte est archivé.</p>
              ) : (
                <>
                  <form className="admin-edit-user" onSubmit={(event) => void updateUserDetails(event)}>
                    <label><span>Nom</span><input name="name" required minLength={2} maxLength={100} defaultValue={userDetail.user.name} /></label>
                    <label><span>E-mail</span><input name="email" required type="email" maxLength={254} defaultValue={userDetail.user.email} /></label>
                    <label><span>Téléphone</span><input name="phone" type="tel" defaultValue={userDetail.user.phone ?? ''} /></label>
                    <button type="submit" disabled={activeAction === userDetail.user.id}>Enregistrer</button>
                  </form>
                  <form className="admin-reset-password" onSubmit={(event) => void submitPasswordReset(event)}>
                    <label><span>Nouveau mot de passe (8 caractères minimum)</span><input required type="password" minLength={8} maxLength={64} value={resetPassword} onChange={(event) => setResetPassword(event.target.value)} /></label>
                    <button type="submit" disabled={activeAction === userDetail.user.id}>Réinitialiser</button>
                  </form>
                </>
              )}
              <div className="admin-user-detail-actions">
                <button type="button" disabled={activeAction === userDetail.user.id} onClick={() => void changeArchiveState(userDetail.user)}>{userDetail.user.archived ? 'Restaurer le compte' : 'Archiver le compte'}</button>
                {!userDetail.user.archived && <button type="button" className="admin-action-danger" disabled={activeAction === userDetail.user.id} onClick={() => void permanentlyDeleteUser(userDetail.user)}>Supprimer définitivement</button>}
              </div>
              <h3>Historique des actions</h3>
              {userDetail.auditHistory.length ? (
                <ul className="admin-audit-list">{userDetail.auditHistory.map((entry) => <li key={entry.id}><strong>{entry.action}</strong><span>{entry.details}</span><small>{entry.actorEmail} · {formatDate(entry.occurredAt)}</small></li>)}</ul>
              ) : <p>Aucune action enregistrée.</p>}
            </section>
            </div>
          )}

          <div className="admin-table-wrap">
            <table className="admin-users-table">
              <thead>
                <tr>
                  <th scope="col">Utilisateur</th>
                  <th scope="col">Rôle</th>
                  <th scope="col">Statut</th>
                  <th scope="col">Inscription</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {isLoading ? (
                  <tr><td className="admin-table-message" colSpan={5}>Chargement des utilisateurs…</td></tr>
                ) : users.length === 0 ? (
                  <tr><td className="admin-table-message" colSpan={5}>Aucun utilisateur ne correspond à ces filtres.</td></tr>
                ) : users.map((user) => (
                  <tr key={user.id}>
                    <td>
                      <strong>{user.name}</strong>
                      <span className="admin-user-email">{user.email} · #{user.id}{user.archived ? ' · Archivé' : ''}</span>
                    </td>
                    <td>
                      <select
                        aria-label={`Rôle de ${user.name}`}
                        value={user.role}
                        className={`admin-role-select admin-role-select--${user.role.toLowerCase()}`}
                        disabled={activeAction === user.id || user.archived}
                        onChange={(event) => void updateRole(user, event.target.value as AdminRole)}
                      >
                        <option value="CLIENT">Client</option>
                        <option value="COACH">Coach</option>
                        <option value="ADMIN">Admin</option>
                      </select>
                    </td>
                    <td><span className={`admin-status admin-status--${user.status.toLowerCase()}`}>{user.archived ? 'Archivé' : statusLabel(user.status)}</span></td>
                    <td>{formatDate(user.createdAt)}</td>
                    <td>
                      <div className="admin-actions">
                        <button type="button" disabled={activeAction === user.id} onClick={() => void openUserDetails(user)}>Fiche</button>
                        {user.archived ? (
                          <button type="button" disabled={activeAction === user.id} onClick={() => void changeArchiveState(user)}>Restaurer</button>
                        ) : user.status === 'PENDING' && user.role === 'COACH' ? (
                          <>
                            <button type="button" disabled={activeAction === user.id} onClick={() => void updateStatus(user, 'ACTIVE')}>Valider</button>
                            <button type="button" className="admin-action-danger" disabled={activeAction === user.id} onClick={() => void updateStatus(user, 'REJECTED')}>Refuser</button>
                          </>
                        ) : user.status === 'ACTIVE' ? (
                          <button type="button" className="admin-action-warning" disabled={activeAction === user.id} onClick={() => void updateStatus(user, 'SUSPENDED')}>Suspendre</button>
                        ) : user.status === 'SUSPENDED' ? (
                          <button type="button" disabled={activeAction === user.id} onClick={() => void updateStatus(user, 'ACTIVE')}>Réactiver</button>
                        ) : <span className="admin-no-action">Aucune action</span>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <footer className="admin-pagination">
            <span>
              {usersPage ? `${usersPage.totalElements} utilisateur(s) · page ${usersPage.totalPages ? usersPage.number + 1 : 0} / ${usersPage.totalPages}` : ''}
            </span>
            <div>
              <button type="button" disabled={!usersPage || usersPage.number <= 0 || isLoading} onClick={() => setPage((current) => Math.max(0, current - 1))}>Précédent</button>
              <button type="button" disabled={!usersPage || usersPage.number + 1 >= usersPage.totalPages || isLoading} onClick={() => setPage((current) => current + 1)}>Suivant</button>
            </div>
          </footer>
          </div>
          {isCreateUserOpen && (
            <div
              className="admin-dialog-backdrop"
              onMouseDown={(event) => {
                if (event.target === event.currentTarget && !isCreatingUser) setIsCreateUserOpen(false)
              }}
            >
              <div
                className="admin-create-dialog"
                role="dialog"
                aria-modal="true"
                aria-labelledby="create-user-title"
                tabIndex={-1}
                ref={createUserDialogRef}
              >
                <div className="admin-dialog-heading">
                  <div>
                    <h2 id="create-user-title">Créer un compte</h2>
                    <p>Ajoutez un nouvel utilisateur à FitGoal.</p>
                  </div>
                  <button
                    type="button"
                    className="admin-dialog-close"
                    aria-label="Fermer"
                    disabled={isCreatingUser}
                    onClick={() => setIsCreateUserOpen(false)}
                  >
                    <X size={18} />
                  </button>
                </div>
                {createUserError && <p className="admin-alert admin-alert--error" role="alert">{createUserError}</p>}
                <form className="admin-create-user" onSubmit={(event) => void createUser(event)}>
                  <div className="admin-create-user-fields">
                    <label><span>Nom</span><input autoFocus required minLength={2} maxLength={100} value={newUser.name} onChange={(event) => setNewUser({ ...newUser, name: event.target.value })} /></label>
                    <label><span>E-mail</span><input required type="email" maxLength={254} value={newUser.email} onChange={(event) => setNewUser({ ...newUser, email: event.target.value })} /></label>
                    <label><span>Téléphone</span><input type="tel" value={newUser.phone} onChange={(event) => setNewUser({ ...newUser, phone: event.target.value })} /></label>
                    <label><span>Mot de passe provisoire</span><input required type="password" minLength={8} maxLength={64} value={newUser.password} onChange={(event) => setNewUser({ ...newUser, password: event.target.value })} /></label>
                    <label><span>Rôle</span><select value={newUser.role} onChange={(event) => setNewUser({ ...newUser, role: event.target.value as AdminRole })}><option value="CLIENT">Client</option><option value="COACH">Coach (en attente)</option><option value="ADMIN">Administrateur</option></select></label>
                  </div>
                  <p>Les invitations par e-mail nécessitent la configuration d’un serveur SMTP.</p>
                  <div className="admin-dialog-actions">
                    <button type="button" className="admin-dialog-cancel" disabled={isCreatingUser} onClick={() => setIsCreateUserOpen(false)}>Annuler</button>
                    <button type="submit" className="admin-create-button" disabled={isCreatingUser}>
                      {isCreatingUser ? 'Création…' : 'Créer le compte'}
                    </button>
                  </div>
                </form>
              </div>
            </div>
          )}
        </section>}
      </div>
    </main>
  )
}

export default AdminDashboardPage
