import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import {
  Activity, ArrowDownToLine, BarChart3, Bell, BookOpen, Bot, CalendarDays, Check, ChevronRight,
  CircleDollarSign, ClipboardList, Dumbbell, FileBarChart, LayoutDashboard, LogOut, Mail,
  MessageCircle, Pencil, Plus, Search, Settings2, Trash2, UserRound, Users, X,
} from 'lucide-react'
import { ApiError, deleteJson, getJson, postJson, putJson } from '../services/api'
import type { CoachClientOption, CoachField, CoachProfile, CoachRecord, CoachResource, CoachSection, CoachSummary } from '../types/coach'
import { useScrollReveal } from '../hooks/useScrollReveal'
import './CoachDashboardPage.css'
import { confirmAlert } from '../utils/sweetAlert'

const sections: CoachSection[] = [
  { id: 'clients', label: 'Clients', shortLabel: 'Clients', description: 'Suivez les dossiers, objectifs et statuts de vos clients.', supportsClient: false, fields: [{ key: 'phone', label: 'Téléphone', type: 'tel' }, { key: 'goal', label: 'Objectif principal' }, { key: 'level', label: 'Niveau', type: 'select', options: ['Débutant', 'Intermédiaire', 'Avancé'] }, { key: 'notes', label: 'Notes de suivi', type: 'textarea' }] },
  { id: 'invitations', label: 'Invitations', shortLabel: 'Invitations', description: 'Invitez un client par e-mail et suivez l’acceptation du lien.', supportsClient: false, fields: [{ key: 'message', label: 'Message d’invitation', type: 'textarea' }] },
  { id: 'exercises', label: 'Exercices', shortLabel: 'Exercices', description: 'Construisez une bibliothèque d’exercices réutilisables.', duplicable: true, fields: [{ key: 'muscleGroup', label: 'Groupe musculaire' }, { key: 'equipment', label: 'Matériel' }, { key: 'difficulty', label: 'Difficulté', type: 'select', options: ['Débutant', 'Intermédiaire', 'Avancé'] }, { key: 'videoUrl', label: 'Lien vidéo', type: 'url' }, { key: 'instructions', label: 'Consignes', type: 'textarea' }] },
  { id: 'sessions', label: 'Séances', shortLabel: 'Séances', description: 'Composez des séances à partir de votre bibliothèque.', duplicable: true, fields: [{ key: 'durationMinutes', label: 'Durée (minutes)', type: 'number' }, { key: 'exercises', label: 'Exercices et séries', type: 'textarea', placeholder: 'Exercice — séries × répétitions' }, { key: 'equipment', label: 'Matériel' }] },
  { id: 'programs', label: 'Programmes', shortLabel: 'Programmes', description: 'Créez et gérez des programmes structurés.', duplicable: true, fields: [{ key: 'goal', label: 'Objectif' }, { key: 'level', label: 'Niveau', type: 'select', options: ['Débutant', 'Intermédiaire', 'Avancé'] }, { key: 'durationWeeks', label: 'Durée (semaines)', type: 'number' }, { key: 'sessionsPerWeek', label: 'Séances par semaine', type: 'number' }, { key: 'sessions', label: 'Séances du programme', type: 'textarea' }] },
  { id: 'assignments', label: 'Programmes assignés', shortLabel: 'Attributions', description: 'Affectez un programme à un client et ajustez son suivi.', supportsClient: true, fields: [{ key: 'programName', label: 'Programme' }, { key: 'startDate', label: 'Date de début', type: 'date' }, { key: 'durationWeeks', label: 'Durée (semaines)', type: 'number' }, { key: 'frequency', label: 'Fréquence hebdomadaire', type: 'number' }, { key: 'objective', label: 'Objectif de suivi', type: 'textarea' }] },
  { id: 'metrics', label: 'Mesures et progrès', shortLabel: 'Mesures', description: 'Enregistrez et corrigez les indicateurs de progression.', supportsClient: true, fields: [{ key: 'measurement', label: 'Mesure', type: 'select', options: ['Poids', 'Répétitions', 'Temps', 'Tour de taille', 'Assiduité', 'Autre'] }, { key: 'value', label: 'Valeur', type: 'number' }, { key: 'unit', label: 'Unité', placeholder: 'kg, cm, répétitions…' }, { key: 'recordedAt', label: 'Date de mesure', type: 'date' }, { key: 'target', label: 'Objectif associé' }] },
  { id: 'offers', label: 'Offres', shortLabel: 'Offres', description: 'Gérez vos tarifs et le contenu de vos forfaits.', fields: [{ key: 'price', label: 'Tarif (€)', type: 'number' }, { key: 'durationDays', label: 'Durée (jours)', type: 'number' }, { key: 'included', label: 'Contenu du forfait', type: 'textarea' }] },
  { id: 'subscriptions', label: 'Abonnements clients', shortLabel: 'Abonnements', description: 'Suivez les abonnements, renouvellements et résiliations.', supportsClient: true, fields: [{ key: 'offerName', label: 'Offre' }, { key: 'price', label: 'Tarif (€)', type: 'number' }, { key: 'startDate', label: 'Début', type: 'date' }, { key: 'renewalDate', label: 'Prochain renouvellement', type: 'date' }] },
  { id: 'conversations', label: 'Conversations', shortLabel: 'Conversations', description: 'Retrouvez les fils de discussion associés à vos clients.', supportsClient: true, fields: [{ key: 'topic', label: 'Sujet' }, { key: 'lastActivity', label: 'Dernière activité', type: 'date' }] },
  { id: 'messages', label: 'Messagerie', shortLabel: 'Messages', description: 'Consultez et gérez les messages de vos clients.', supportsClient: true, fields: [{ key: 'conversation', label: 'Sujet / conversation' }, { key: 'content', label: 'Message', type: 'textarea', required: true }] },
  { id: 'ai-suggestions', label: 'Assistant IA', shortLabel: 'Assistant IA', description: 'Générez des brouillons personnalisés, puis éditez-les avant validation.', supportsClient: true, fields: [{ key: 'contentType', label: 'Contenu à générer', type: 'select', options: ['Programme', 'Séance', 'Exercice'] }, { key: 'goal', label: 'Objectif client' }, { key: 'level', label: 'Niveau client', type: 'select', options: ['Débutant', 'Intermédiaire', 'Avancé'] }, { key: 'constraints', label: 'Contraintes et précautions', type: 'textarea' }, { key: 'generatedContent', label: 'Contenu généré / modifié', type: 'textarea' }] },
  { id: 'reports', label: 'Rapports et KPI', shortLabel: 'Rapports', description: 'Enregistrez vos indicateurs, seuils et rapports périodiques.', fields: [{ key: 'metric', label: 'Indicateur' }, { key: 'period', label: 'Période', type: 'select', options: ['Semaine', 'Mois', 'Trimestre', 'Année'] }, { key: 'target', label: 'Objectif / seuil', type: 'number' }, { key: 'frequency', label: 'Fréquence du rapport', type: 'select', options: ['Manuel', 'Hebdomadaire', 'Mensuel'] }] },
]

const labels: Record<string, string> = {
  ACTIVE: 'Actif', INACTIVE: 'Inactif', ARCHIVED: 'Archivé', PENDING: 'En attente', SENT: 'Envoyée', ACCEPTED: 'Acceptée',
  EXPIRED: 'Expirée', DRAFT: 'Brouillon', PAUSED: 'En pause', COMPLETED: 'Terminée', CANCELLED: 'Annulé',
  UNREAD: 'Non lu', READ: 'Lu', APPROVED: 'Validé', REJECTED: 'Rejeté',
}

const statusOptions: Partial<Record<CoachResource, string[]>> = {
  clients: ['ACTIVE', 'INACTIVE', 'ARCHIVED'], invitations: ['PENDING', 'SENT', 'ACCEPTED', 'EXPIRED'],
  exercises: ['ACTIVE', 'ARCHIVED'], sessions: ['DRAFT', 'ACTIVE', 'ARCHIVED'], programs: ['DRAFT', 'ACTIVE', 'ARCHIVED'],
  assignments: ['ACTIVE', 'PAUSED', 'COMPLETED', 'CANCELLED'], metrics: ['ACTIVE', 'ARCHIVED'], offers: ['ACTIVE', 'INACTIVE'],
  subscriptions: ['ACTIVE', 'PAUSED', 'CANCELLED', 'EXPIRED'], conversations: ['ACTIVE', 'ARCHIVED'],
  messages: ['UNREAD', 'READ', 'ARCHIVED'], 'ai-suggestions': ['DRAFT', 'APPROVED', 'REJECTED'], reports: ['ACTIVE', 'ARCHIVED'],
}

function errorText(error: unknown) {
  if (error instanceof ApiError && error.status === 403) return 'Un compte coach actif est nécessaire pour accéder à cet espace.'
  if (error instanceof ApiError && error.status === 401) return 'Votre session a expiré. Reconnectez-vous.'
  return error instanceof Error ? error.message : 'Une erreur est survenue. Réessayez.'
}

function exportCsv(resource: string, rows: CoachRecord[]) {
  const quote = (value: unknown) => `"${String(value ?? '').replaceAll('"', '""')}"`
  const headers = ['Titre', 'Client', 'Statut', 'Résumé', ...new Set(rows.flatMap((row) => Object.keys(row.details ?? {})))]
  const lines = rows.map((row) => [row.title, row.clientEmail, row.status, row.summary, ...headers.slice(4).map((key) => row.details[key])].map(quote).join(','))
  const csv = `\uFEFF${headers.map(quote).join(',')}\r\n${lines.join('\r\n')}`
  const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }))
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = `fitgoal-${resource}-${new Date().toISOString().slice(0, 10)}.csv`
  anchor.click()
  URL.revokeObjectURL(url)
}

function CoachDashboardPage({ name }: { name: string }) {
  const revealRef = useScrollReveal<HTMLElement>('.coach-kpi, .coach-card, .coach-data-card, .coach-metric-chart, .coach-record-card')
  const [profile, setProfile] = useState<CoachProfile | null>(null)
  const [summary, setSummary] = useState<CoachSummary | null>(null)
  const [active, setActive] = useState<'overview' | CoachResource>('overview')
  const [items, setItems] = useState<CoachRecord[]>([])
  const [clients, setClients] = useState<CoachRecord[]>([])
  const [availableClients, setAvailableClients] = useState<CoachClientOption[]>([])
  const [areAvailableClientsLoading, setAreAvailableClientsLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [clientFilter, setClientFilter] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editing, setEditing] = useState<CoachRecord | null>(null)
  const [isFormOpen, setIsFormOpen] = useState(false)
  const [isProfileOpen, setIsProfileOpen] = useState(false)
  const [isGenerating, setIsGenerating] = useState(false)
  const [profileBusy, setProfileBusy] = useState(false)
  const [profileForm, setProfileForm] = useState({ name, phone: '', specialties: '', credentials: '' })

  const section = useMemo(() => sections.find((item) => item.id === active) ?? null, [active])

  const loadProfileAndSummary = useCallback(async () => {
    try {
      const [nextProfile, nextSummary] = await Promise.all([
        getJson<CoachProfile>('/coach/profile'), getJson<CoachSummary>('/coach/summary'),
      ])
      setProfile(nextProfile)
      setProfileForm({ name: nextProfile.name, phone: nextProfile.phone ?? '', specialties: nextProfile.specialties ?? '', credentials: nextProfile.credentials ?? '' })
      setSummary(nextSummary)
    } catch (requestError) {
      setError(errorText(requestError))
    }
  }, [])

  const loadClients = useCallback(async () => {
    try { setClients(await getJson<CoachRecord[]>('/coach/clients')) } catch (requestError) { setError(errorText(requestError)) }
  }, [])

  const loadAvailableClients = useCallback(async () => {
    setAreAvailableClientsLoading(true)
    try {
      setAvailableClients(await getJson<CoachClientOption[]>('/coach/available-clients'))
    } catch (requestError) {
      setError(errorText(requestError))
    } finally {
      setAreAvailableClientsLoading(false)
    }
  }, [])

  const loadSection = useCallback(async () => {
    if (!section) return
    setIsLoading(true)
    setError('')
    const params = new URLSearchParams()
    if (search.trim()) params.set('search', search.trim())
    if (clientFilter) params.set('clientEmail', clientFilter)
    try {
      const query = params.size ? `?${params.toString()}` : ''
      setItems(await getJson<CoachRecord[]>(`/coach/${section.id}${query}`))
    } catch (requestError) {
      setError(errorText(requestError))
    } finally {
      setIsLoading(false)
    }
  }, [section, search, clientFilter])

  useEffect(() => { void loadProfileAndSummary(); void loadClients(); void loadAvailableClients() }, [loadProfileAndSummary, loadClients, loadAvailableClients])
  useEffect(() => { void loadSection() }, [loadSection])

  function startCreate() {
    setEditing(null)
    setError('')
    setIsFormOpen(true)
  }

  async function saveRecord(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!section) return
    const form = new FormData(event.currentTarget)
    const details: Record<string, string> = {}
    for (const field of section.fields) details[field.key] = String(form.get(field.key) ?? '').trim()
    const payload = {
      title: String(form.get('title') ?? '').trim(),
      summary: String(form.get('summary') ?? '').trim(),
      clientEmail: String(form.get('clientEmail') ?? '').trim() || null,
      status: String(form.get('status') ?? 'ACTIVE'),
      details,
    }
    setError('')
    try {
      if (editing) await putJson<CoachRecord>(`/coach/${section.id}/${editing.id}`, payload)
      else await postJson<CoachRecord>(`/coach/${section.id}`, payload)
      setNotice(editing ? 'Les modifications ont été enregistrées.' : 'Élément ajouté avec succès.')
      setIsFormOpen(false)
      setEditing(null)
      await Promise.all([loadSection(), loadClients(), loadProfileAndSummary()])
    } catch (requestError) { setError(errorText(requestError)) }
  }

  async function removeRecord(item: CoachRecord) {
    if (!section || !(await confirmAlert({ title: `Supprimer « ${item.title} » ? Cette action est définitive.` }))) return
    try {
      await deleteJson<void>(`/coach/${section.id}/${item.id}`)
      setNotice('Élément supprimé.')
      await Promise.all([loadSection(), loadClients(), loadProfileAndSummary()])
    } catch (requestError) { setError(errorText(requestError)) }
  }

  async function duplicateRecord(item: CoachRecord) {
    if (!section) return
    try {
      await postJson<CoachRecord>(`/coach/${section.id}/${item.id}/duplicate`, {})
      setNotice('Une copie a été créée.')
      await loadSection()
    } catch (requestError) { setError(errorText(requestError)) }
  }

  async function generateSuggestion() {
    const form = document.querySelector<HTMLFormElement>('.coach-record-form')
    if (!form || !section) return
    const data = new FormData(form)
    setIsGenerating(true)
    setError('')
    try {
      const suggestion = await postJson<{ content: string }>('/coach/ai/generate', {
        clientEmail: data.get('clientEmail'),
        contentType: data.get('contentType'),
        goal: data.get('goal'),
        level: data.get('level'),
        constraints: data.get('constraints'),
      })
      const target = form.elements.namedItem('generatedContent') as HTMLTextAreaElement | null
      if (target) {
        const setter = Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype, 'value')?.set
        setter?.call(target, suggestion.content)
        target.dispatchEvent(new Event('input', { bubbles: true }))
        target.dispatchEvent(new Event('change', { bubbles: true }))
      }
      setNotice('Brouillon IA généré. Relisez-le avant de l’enregistrer.')
    } catch (requestError) { setError(errorText(requestError)) }
    finally { setIsGenerating(false) }
  }

  async function saveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setProfileBusy(true)
    setError('')
    try {
      const updated = await putJson<CoachProfile>('/coach/profile', profileForm)
      setProfile(updated)
      setNotice('Votre profil a été mis à jour.')
      setIsProfileOpen(false)
    } catch (requestError) { setError(errorText(requestError)) }
    finally { setProfileBusy(false) }
  }

  async function deactivateAccount() {
    if (!(await confirmAlert({ title: 'Désactiver votre compte coach ? Vous serez déconnecté et devrez contacter l’assistance pour le réactiver.' }))) return
    try {
      await deleteJson<void>('/coach/profile')
      await postJson<void>('/auth/logout', {})
      window.location.replace('/connexion')
    } catch (requestError) { setError(errorText(requestError)) }
  }

  async function logout() {
    try { await postJson<void>('/auth/logout', {}); window.location.replace('/connexion') }
    catch (requestError) { setError(errorText(requestError)) }
  }

  function editRecord(item: CoachRecord) {
    setEditing(item)
    setIsFormOpen(true)
    setError('')
  }

  return (
    <main ref={revealRef} className="coach-app animate-page-enter min-h-screen bg-[#f6f8f7] text-[#10251f]">
      <header className="coach-topbar">
        <a className="coach-brand" href="/" aria-label="FitGoal, accueil"><span className="coach-brand-mark"><Dumbbell size={18} /></span><span>FIT<span>GOAL</span></span></a>
        <h1 className="coach-topbar-title">{section?.label ?? 'Tableau de bord'}</h1>
        <div className="coach-topbar-right">
          <span className="coach-welcome">Bonjour, <strong>{profile?.name ?? name}</strong></span>
          <button className="coach-icon-button" type="button" onClick={() => setActive('messages')} aria-label="Ouvrir la messagerie"><Bell size={18}/>{summary?.unreadMessages ? <i>{summary.unreadMessages}</i> : null}</button>
          <button className="coach-profile-button" type="button" onClick={() => setIsProfileOpen(true)}><UserRound size={16}/><span>Mon profil</span></button>
        </div>
      </header>

      <div className="coach-shell">
        <aside className="coach-sidebar" aria-label="Navigation coach">
          <button className={`coach-nav-item${active === 'overview' ? ' is-active' : ''}`} onClick={() => setActive('overview')} type="button"><LayoutDashboard size={17}/>Vue d’ensemble</button>
          {sections.slice(0, 2).map((item, index) => <NavItem key={item.id} item={item} active={active === item.id} count={item.id === 'clients' ? summary?.clients : undefined} icon={index === 0 ? <Users size={17}/> : <Mail size={17}/>} onClick={() => { setActive(item.id); setNotice('') }}/>) }
          {sections.slice(2, 6).map((item, index) => <NavItem key={item.id} item={item} active={active === item.id} icon={[<Dumbbell size={17}/>, <CalendarDays size={17}/>, <BookOpen size={17}/>, <ClipboardList size={17}/>][index]} onClick={() => { setActive(item.id); setNotice('') }}/>) }
          {sections.slice(6).map((item, index) => <NavItem key={item.id} item={item} active={active === item.id} count={item.id === 'messages' ? summary?.unreadMessages : undefined} icon={[<Activity size={17}/>, <CircleDollarSign size={17}/>, <CircleDollarSign size={17}/>, <MessageCircle size={17}/>, <Mail size={17}/>, <Bot size={17}/>, <FileBarChart size={17}/>][index]} onClick={() => { setActive(item.id); setNotice('') }}/>) }
          <button className="coach-nav-item coach-sidebar-logout" type="button" onClick={() => void logout()}><LogOut size={17}/><span>Déconnexion</span></button>
        </aside>

        <section className="coach-main">
          {error && <div className="coach-alert coach-alert-error" role="alert"><span>{error}</span><button type="button" onClick={() => setError('')} aria-label="Fermer"><X size={16}/></button></div>}
          {notice && <div className="coach-alert coach-alert-success" role="status"><Check size={16}/><span>{notice}</span><button type="button" onClick={() => setNotice('')} aria-label="Fermer"><X size={16}/></button></div>}
          {active === 'overview' ? (
            <Overview summary={summary} profile={profile} setActive={setActive}/>
          ) : section ? (
            <>
              <div className="coach-page-heading">
                <div><span className="coach-eyebrow">ESPACE COACH / {section.shortLabel.toUpperCase()}</span><h1>{section.label}</h1><p>{section.description}</p></div>
                <div className="coach-heading-actions">
                  <button className="coach-secondary-button" type="button" onClick={() => exportCsv(section.id, items)}><ArrowDownToLine size={16}/>Exporter</button>
                  <button className="coach-primary-button" type="button" onClick={startCreate}><Plus size={16}/>Ajouter</button>
                </div>
              </div>
              {section.id === 'metrics' && <MetricsChart items={items}/>}
              <div className="coach-data-card">
                <div className="coach-list-toolbar">
                  <label className="coach-search"><Search size={16}/><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder={`Rechercher ${section.shortLabel.toLowerCase()}…`} /></label>
                  {section.supportsClient && <select value={clientFilter} onChange={(event) => setClientFilter(event.target.value)} aria-label="Filtrer par client"><option value="">Tous les clients</option>{clients.map((client) => <option key={client.id} value={client.clientEmail ?? ''}>{client.title}</option>)}</select>}
                  <span className="coach-result-count">{items.length} élément{items.length > 1 ? 's' : ''}</span>
                </div>
                {isLoading ? <div className="coach-empty"><span className="coach-loader"/>Chargement…</div> : items.length ? (
                  <div className="coach-record-list">{items.map((item) => <RecordCard key={item.id} item={item} section={section} onEdit={editRecord} onDelete={(record) => void removeRecord(record)} onDuplicate={(record) => void duplicateRecord(record)} onStatus={async (record, status) => {
                    try { await putJson(`/coach/${section.id}/${record.id}`, { title: record.title, summary: record.summary, clientEmail: record.clientEmail, status, details: record.details }); await loadSection(); await loadProfileAndSummary() }
                    catch (requestError) { setError(errorText(requestError)) }
                  }}/>)}</div>
                ) : <div className="coach-empty"><span className="coach-empty-icon"><Search size={21}/></span><strong>Aucun élément pour le moment</strong><span>Ajoutez votre premier élément pour commencer.</span><button type="button" className="coach-primary-button" onClick={startCreate}><Plus size={16}/>Ajouter {section.shortLabel.toLowerCase()}</button></div>}
              </div>
            </>
          ) : null}
        </section>
      </div>

      {isFormOpen && section && <RecordDialog section={section} editing={editing} clients={availableClients} clientsLoading={areAvailableClientsLoading} busy={isGenerating} onClose={() => { setIsFormOpen(false); setEditing(null) }} onSubmit={(event) => void saveRecord(event)} onGenerate={() => void generateSuggestion()}/>}
      {isProfileOpen && <div className="coach-modal-backdrop" onMouseDown={(event) => { if (event.currentTarget === event.target) setIsProfileOpen(false) }}><section className="coach-modal" role="dialog" aria-modal="true" aria-labelledby="coach-profile-title"><div className="coach-modal-header"><div><span className="coach-eyebrow">K1 · PROFIL PROFESSIONNEL</span><h2 id="coach-profile-title">Mon profil coach</h2></div><button className="coach-icon-button" type="button" onClick={() => setIsProfileOpen(false)} aria-label="Fermer"><X size={18}/></button></div><form className="coach-form-grid" onSubmit={(event) => void saveProfile(event)}><Field label="Nom complet" name="name" required value={profileForm.name} onChange={(value) => setProfileForm({ ...profileForm, name: value })}/><Field label="E-mail" name="email" value={profile?.email ?? ''} disabled/><Field label="Téléphone" name="phone" value={profileForm.phone} onChange={(value) => setProfileForm({ ...profileForm, phone: value })}/><Field label="Spécialités" name="specialties" value={profileForm.specialties} onChange={(value) => setProfileForm({ ...profileForm, specialties: value })}/><label className="coach-field coach-field-wide"><span>Diplômes et certifications</span><textarea rows={3} value={profileForm.credentials} onChange={(event) => setProfileForm({ ...profileForm, credentials: event.target.value })}/></label><div className="coach-modal-actions coach-field-wide"><button className="coach-secondary-button" type="button" onClick={() => setIsProfileOpen(false)}>Annuler</button><button className="coach-primary-button" disabled={profileBusy} type="submit">{profileBusy ? 'Enregistrement…' : 'Enregistrer'}</button></div></form><div className="coach-danger-zone"><div><strong>Désactiver mon compte</strong><span>Votre accès sera suspendu.</span></div><button className="coach-danger-button" type="button" onClick={() => void deactivateAccount()}>Désactiver</button></div></section></div>}
    </main>
  )
}

function NavItem({ item, active, count, icon, onClick }: { item: CoachSection; active: boolean; count?: number; icon: React.ReactNode; onClick: () => void }) {
  return <button className={`coach-nav-item${active ? ' is-active' : ''}`} type="button" onClick={onClick}>{icon}<span>{item.shortLabel}</span>{count ? <i>{count}</i> : null}</button>
}

function Overview({ summary, profile, setActive }: { summary: CoachSummary | null; profile: CoachProfile | null; setActive: (section: 'overview' | CoachResource) => void }) {
  return <div className="coach-overview">
    <div className="coach-page-heading"><div><span className="coach-eyebrow">VOTRE ESPACE PROFESSIONNEL</span><h1>Bonjour {profile?.name?.split(' ')[0] ?? 'Coach'} 👋</h1><p>Voici le résumé de votre activité et les éléments à suivre.</p></div><span className="coach-date"><CalendarDays size={15}/>{new Intl.DateTimeFormat('fr-FR', { dateStyle: 'long' }).format(new Date())}</span></div>
    <div className="coach-kpi-grid">
      <Kpi icon={<Users size={18}/>} label="Clients actifs" value={summary?.clients ?? 0} color="green" onClick={() => setActive('clients')}/>
      <Kpi icon={<BookOpen size={18}/>} label="Programmes" value={summary?.programs ?? 0} color="orange" onClick={() => setActive('programs')}/>
      <Kpi icon={<ClipboardList size={18}/>} label="Programmes assignés" value={summary?.assignments ?? 0} color="green" onClick={() => setActive('assignments')}/>
      <Kpi icon={<MessageCircle size={18}/>} label="Messages non lus" value={summary?.unreadMessages ?? 0} color="orange" onClick={() => setActive('messages')}/>
      <Kpi icon={<CircleDollarSign size={18}/>} label="Revenu mensuel estimé" value={new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 }).format(summary?.estimatedMonthlyRevenue ?? 0)} color="green" onClick={() => setActive('subscriptions')}/>
      <Kpi icon={<BarChart3 size={18}/>} label="Rétention abonnements" value={`${summary?.retentionRate ?? 0}%`} color="orange" onClick={() => setActive('reports')}/>
      <Kpi icon={<Activity size={18}/>} label="Assiduité moyenne saisie" value={`${summary?.attendanceRate ?? 0}%`} color="green" onClick={() => setActive('metrics')}/>
    </div>
    <div className="coach-overview-grid">
      <section className="coach-card coach-welcome-card"><div className="coach-welcome-icon"><Dumbbell size={22}/></div><div><span className="coach-eyebrow">FITGOAL COACH</span><h2>Votre suivi, au même endroit</h2><p>Gérez vos clients, programmes et mesures depuis un espace unique.</p><button className="coach-text-link" type="button" onClick={() => setActive('clients')}>Voir mes clients <ChevronRight size={16}/></button></div></section>
      <section className="coach-card coach-quick-actions"><div className="coach-card-heading"><div><h2>Accès rapide</h2><p>Reprenez là où vous en étiez</p></div><Settings2 size={18}/></div>{[['clients','Ajouter un client',<Users size={16}/>],['programs','Créer un programme',<BookOpen size={16}/>],['metrics','Saisir une mesure',<Activity size={16}/>],['reports','Créer un rapport',<BarChart3 size={16}/>]].map(([id,label,icon])=><button key={String(id)} type="button" onClick={() => setActive(id as CoachResource)}>{icon}<span>{label}</span><ChevronRight size={15}/></button>)}</section>
      <section className="coach-card coach-subscription-card"><div className="coach-card-heading"><div><h2>Services et revenus</h2><p>Offres et abonnements de votre activité</p></div><CircleDollarSign size={19}/></div><div className="coach-subscription-count"><strong>{summary?.activeSubscriptions ?? 0}</strong><span>abonnement(s) actif(s)</span></div><button className="coach-text-link" type="button" onClick={() => setActive('subscriptions')}>Gérer les abonnements <ChevronRight size={16}/></button></section>
      <section className="coach-card coach-ai-card"><div className="coach-ai-art"><Bot size={26}/></div><div><span className="coach-eyebrow">ASSISTANT IA</span><h2>Préparez votre prochain programme</h2><p>Créez un brouillon adapté au niveau et aux objectifs de votre client.</p><button className="coach-primary-button" type="button" onClick={() => setActive('ai-suggestions')}>Ouvrir l’assistant <ChevronRight size={15}/></button></div></section>
    </div>
  </div>
}

function Kpi({ icon, label, value, color, onClick }: { icon: React.ReactNode; label: string; value: number | string; color: string; onClick: () => void }) {
  return <button type="button" className={`coach-kpi coach-kpi-${color}`} onClick={onClick}><span className="coach-kpi-icon">{icon}</span><span className="coach-kpi-label">{label}</span><strong>{value}</strong><span className="coach-kpi-link">Voir les détails <ChevronRight size={14}/></span></button>
}

function RecordCard({ item, section, onEdit, onDelete, onDuplicate, onStatus }: { item: CoachRecord; section: CoachSection; onEdit: (item: CoachRecord) => void; onDelete: (item: CoachRecord) => void; onDuplicate: (item: CoachRecord) => void; onStatus: (item: CoachRecord, status: string) => void }) {
  const details = Object.entries(item.details ?? {}).filter(([, value]) => value !== null && value !== '' && value !== undefined)
  const nextStatus = item.resource === 'messages' ? (item.status === 'READ' ? 'UNREAD' : 'READ') : item.resource === 'subscriptions' ? 'CANCELLED' : item.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE'
  return <article className="coach-record-card"><div className="coach-record-main"><span className="coach-record-icon"><ResourceIcon resource={item.resource}/></span><div className="coach-record-copy"><div className="coach-record-title-row"><h2>{item.title}</h2><span className={`coach-status coach-status-${item.status.toLowerCase()}`}>{labels[item.status] ?? item.status}</span></div>{item.summary && <p className="coach-record-summary">{item.summary}</p>}<div className="coach-record-meta">{item.clientEmail && <span><UserRound size={13}/>{item.clientEmail}</span>}<span><CalendarDays size={13}/>{new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' }).format(new Date(item.updatedAt))}</span></div>{details.length > 0 && <div className="coach-detail-chips">{details.slice(0, 4).map(([key,value])=><span key={key}><b>{keyLabels[key] ?? key} :</b> {String(value).length > 120 ? `${String(value).slice(0, 120)}…` : String(value)}</span>)}</div>}</div></div><div className="coach-record-actions"><button type="button" title="Modifier" aria-label={`Modifier ${item.title}`} onClick={() => onEdit(item)}><Pencil size={15}/></button>{section.duplicable && <button type="button" title="Dupliquer" aria-label={`Dupliquer ${item.title}`} onClick={() => onDuplicate(item)}><ClipboardList size={15}/></button>}{item.resource === 'messages' && <button type="button" onClick={() => onStatus(item, nextStatus)}>{item.status === 'READ' ? 'Non lu' : 'Marquer lu'}</button>}{item.resource === 'clients' && <button type="button" onClick={() => onStatus(item, nextStatus)}>{item.status === 'ARCHIVED' ? 'Restaurer' : 'Archiver'}</button>}<button className="is-danger" type="button" title="Supprimer" aria-label={`Supprimer ${item.title}`} onClick={() => onDelete(item)}><Trash2 size={15}/></button></div></article>
}

function MetricsChart({ items }: { items: CoachRecord[] }) {
  const points = items.map((item) => ({ item, value: Number(item.details?.value) })).filter((point) => Number.isFinite(point.value)).slice(0, 8)
  const maximum = Math.max(1, ...points.map((point) => point.value))
  return <section className="coach-metric-chart"><div className="coach-card-heading"><div><h2>Mesures récentes</h2><p>Comparaison des dernières valeurs enregistrées</p></div><Activity size={18}/></div>{points.length ? <div className="coach-metric-bars">{points.map(({ item, value }) => <div className="coach-metric-bar-row" key={item.id}><span className="coach-metric-bar-label">{item.details.measurement ? String(item.details.measurement) : item.title}<small>{item.clientEmail ?? 'Client non précisé'}</small></span><div className="coach-metric-bar-track"><span style={{ width: `${Math.max(4, value / maximum * 100)}%` }}/></div><strong>{value} {String(item.details.unit ?? '')}</strong></div>)}</div> : <p className="coach-metric-chart-empty">Ajoutez des mesures numériques pour afficher la comparaison.</p>}</section>
}

function ResourceIcon({ resource }: { resource: CoachResource }) {
  if (['clients'].includes(resource)) return <Users size={18}/>;
  if (['programs','sessions','exercises','assignments'].includes(resource)) return <Dumbbell size={18}/>;
  if (['messages','conversations'].includes(resource)) return <MessageCircle size={18}/>;
  if (resource === 'metrics') return <Activity size={18}/>;
  if (resource === 'offers' || resource === 'subscriptions') return <CircleDollarSign size={18}/>;
  if (resource === 'ai-suggestions') return <Bot size={18}/>;
  return <FileBarChart size={18}/>;
}

const keyLabels: Record<string, string> = { goal: 'Objectif', level: 'Niveau', durationWeeks: 'Durée', sessionsPerWeek: 'Séances/sem.', programName: 'Programme', startDate: 'Début', frequency: 'Fréquence', measurement: 'Mesure', value: 'Valeur', unit: 'Unité', recordedAt: 'Date', price: 'Tarif', durationDays: 'Durée', contentType: 'Type', period: 'Période', target: 'Objectif' }

function RecordDialog({ section, editing, clients, clientsLoading, busy, onClose, onSubmit, onGenerate }: { section: CoachSection; editing: CoachRecord | null; clients: CoachClientOption[]; clientsLoading: boolean; busy: boolean; onClose: () => void; onSubmit: (event: FormEvent<HTMLFormElement>) => void; onGenerate: () => void }) {
  return <div className="coach-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !busy) onClose() }}><section className="coach-modal coach-record-modal" role="dialog" aria-modal="true" aria-labelledby="coach-record-title"><div className="coach-modal-header"><div><span className="coach-eyebrow">{section.shortLabel.toUpperCase()}</span><h2 id="coach-record-title">{editing ? 'Modifier' : 'Ajouter'} · {section.shortLabel}</h2></div><button className="coach-icon-button" type="button" onClick={onClose} disabled={busy} aria-label="Fermer"><X size={18}/></button></div><form className="coach-record-form coach-form-grid" onSubmit={onSubmit}><Field label="Nom / titre" name="title" required defaultValue={editing?.title ?? ''}/><label className="coach-field"><span>Statut</span><select name="status" defaultValue={editing?.status ?? 'ACTIVE'}>{(statusOptions[section.id] ?? ['ACTIVE','DRAFT','ARCHIVED']).map((status) => <option key={status} value={status}>{labels[status] ?? status}</option>)}</select></label>{section.supportsClient && <label className="coach-field"><span>Client</span><select name="clientEmail" defaultValue={editing?.clientEmail ?? ''}><option value="">{clientsLoading ? 'Chargement des clients…' : clients.length ? 'Sélectionner un client' : 'Aucun client actif associé'}</option>{clients.map((client) => <option key={client.id} value={client.email}>{client.name} · {client.email}</option>)}</select></label>}{!section.supportsClient && section.id === 'invitations' && <Field label="E-mail du client invité" name="clientEmail" type="email" required defaultValue={editing?.clientEmail ?? ''}/>}<label className="coach-field coach-field-wide"><span>Résumé</span><textarea name="summary" rows={2} defaultValue={editing?.summary ?? ''}/></label>{section.fields.map((field) => <FormField key={field.key} field={field} value={editing?.details?.[field.key]}/>) }{section.id === 'ai-suggestions' && <div className="coach-field-wide coach-ai-generate"><span>Génération assistée par le modèle IA configuré par FitGoal.</span><button className="coach-secondary-button" type="button" disabled={busy} onClick={onGenerate}><Bot size={16}/>{busy ? 'Génération…' : 'Générer un brouillon'}</button></div>}<div className="coach-modal-actions coach-field-wide"><button className="coach-secondary-button" type="button" onClick={onClose} disabled={busy}>Annuler</button><button className="coach-primary-button" type="submit" disabled={busy}>{editing ? 'Enregistrer' : 'Créer'}</button></div></form></section></div>
}

function Field({ label, name, type = 'text', required, value, defaultValue, disabled, onChange }: { label: string; name: string; type?: string; required?: boolean; value?: string; defaultValue?: string; disabled?: boolean; onChange?: (value: string) => void }) {
  return <label className="coach-field"><span>{label}</span><input name={name} type={type} required={required} value={value} defaultValue={defaultValue} disabled={disabled} onChange={onChange ? (event) => onChange(event.target.value) : undefined}/></label>
}

function FormField({ field, value }: { field: CoachField; value: unknown }) {
  return <label className="coach-field"><span>{field.label}</span>{field.type === 'textarea' ? <textarea name={field.key} rows={3} required={field.required} defaultValue={String(value ?? '')} placeholder={field.placeholder}/> : field.type === 'select' ? <select name={field.key} required={field.required} defaultValue={String(value ?? '')}><option value="">Sélectionner…</option>{field.options?.map((option) => <option key={option} value={option}>{option}</option>)}</select> : <input name={field.key} type={field.type ?? 'text'} required={field.required} defaultValue={String(value ?? '')} placeholder={field.placeholder} min={field.type === 'number' ? '0' : undefined} step={field.type === 'number' ? 'any' : undefined}/>}</label>
}

export default CoachDashboardPage
