import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Download, Plus, RefreshCw, ShieldAlert, Trash2 } from 'lucide-react'
import { ApiError, deleteJson, getJson, patchJson, postJson } from '../services/api'
import type { ModerationAction, ModerationReport, ModerationSeverity, ModerationStats, ModerationTerm, ModerationType } from '../types/moderation'
import { confirmAlert } from '../utils/sweetAlert'

const typeLabels: Record<ModerationType, string> = { PROGRAM: 'Programme', MESSAGE: 'Message', REVIEW: 'Avis' }
const labels = (key: string) => ({ PENDING: 'En attente', RESOLVED: 'Traité', REJECTED: 'Rejeté', LOW: 'Faible', MEDIUM: 'Modérée', HIGH: 'Élevée', CRITICAL: 'Critique', VISIBLE: 'Visible', HIDDEN: 'Masqué', IN_REVIEW: 'En révision' }[key] ?? key)
const errorText = (error: unknown) => error instanceof ApiError && error.status === 401 ? 'Session expirée.' : 'Action impossible. Vérifiez les données puis réessayez.'

function AdminModerationPanel() {
  const [reports, setReports] = useState<ModerationReport[]>([])
  const [terms, setTerms] = useState<ModerationTerm[]>([])
  const [stats, setStats] = useState<ModerationStats | null>(null)
  const [history, setHistory] = useState<ModerationAction[]>([])
  const [selected, setSelected] = useState<ModerationReport | null>(null)
  const [type, setType] = useState('')
  const [status, setStatus] = useState('')
  const [severity, setSeverity] = useState('')
  const [message, setMessage] = useState('')
  const [termKind, setTermKind] = useState<'CATEGORY' | 'RULE'>('CATEGORY')
  const [newTerm, setNewTerm] = useState('')
  const [newTermDescription, setNewTermDescription] = useState('')
  const [showCreate, setShowCreate] = useState(false)

  const refresh = useCallback(async () => {
    try {
      const params = new URLSearchParams()
      if (type) params.set('type', type)
      if (status) params.set('status', status)
      if (severity) params.set('severity', severity)
      const [items, dictionary, summary] = await Promise.all([
        getJson<ModerationReport[]>(`/admin/moderation/reports?${params}`),
        getJson<ModerationTerm[]>('/admin/moderation/terms'),
        getJson<ModerationStats>('/admin/moderation/stats'),
      ])
      setReports(items); setTerms(dictionary); setStats(summary)
      if (selected) setSelected(items.find((item) => item.id === selected.id) ?? null)
    } catch (error) { setMessage(errorText(error)) }
  }, [type, status, severity, selected?.id])
  useEffect(() => { void refresh() }, [refresh])
  useEffect(() => {
    if (!selected) { setHistory([]); return }
    getJson<ModerationAction[]>(`/admin/moderation/reports/${selected.id}/history`).then(setHistory).catch(() => setHistory([]))
  }, [selected?.id, reports])

  async function createReport(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setMessage('')
    const form = new FormData(event.currentTarget)
    const formElement = event.currentTarget
    try {
      const item = await postJson<ModerationReport>('/admin/moderation/reports', {
        contentType: form.get('contentType'), contentTitle: form.get('contentTitle'), contentBody: form.get('contentBody'),
        contentAuthor: form.get('contentAuthor') || null, reason: form.get('reason'), category: form.get('category'), severity: form.get('severity'),
      })
      setSelected(item); setShowCreate(false); formElement.reset(); await refresh()
    } catch (error) { setMessage(errorText(error)) }
  }

  async function update(id: number, values: Record<string, unknown>) {
    setMessage('')
    try { await patchJson<ModerationReport>(`/admin/moderation/reports/${id}`, values); await refresh() }
    catch (error) { setMessage(errorText(error)) }
  }

  async function remove(id: number) {
    if (!(await confirmAlert({ title: 'Supprimer définitivement ce signalement ?' }))) return
    try { await deleteJson<void>(`/admin/moderation/reports/${id}`); setSelected(null); await refresh() }
    catch (error) { setMessage(errorText(error)) }
  }

  async function cleanClosed() { if (!(await confirmAlert({ title: "Supprimer tous les signalements traités et rejetés ?" }))) return; try { await deleteJson<void>("/admin/moderation/reports/closed"); setSelected(null); await refresh() } catch (error) { setMessage(errorText(error)) } }
  async function sanction(id: number, sanctionType: 'WARN' | 'SUSPEND') {
    const prompt = sanctionType === 'SUSPEND' ? 'Suspendre le compte associé à ce contenu ?' : 'Ajouter un avertissement à la décision de modération ?'
    if (!(await confirmAlert({ title: prompt }))) return
    try { await postJson<void>(`/admin/moderation/reports/${id}/sanction?type=${sanctionType}`, {}); await refresh() }
    catch (error) { setMessage(errorText(error)) }
  }

  async function submitTerm(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    try { await postJson<ModerationTerm>('/admin/moderation/terms', { kind: termKind, value: newTerm, description: newTermDescription }); setNewTerm(''); setNewTermDescription(''); await refresh() }
    catch (error) { setMessage(errorText(error)) }
  }

  async function exportCsv() {
    try {
      const response = await fetch('/api/admin/moderation/export', { credentials: 'include' })
      if (!response.ok) throw new ApiError('Export impossible', response.status)
      const url = URL.createObjectURL(await response.blob()); const link = document.createElement('a'); link.href = url; link.download = 'fitgoal-moderation.csv'; link.click(); URL.revokeObjectURL(url)
    } catch (error) { setMessage(errorText(error)) }
  }

  return <section className="admin-main admin-moderation-main">
    <div className="admin-title-row"><div><h1> Modération de contenu</h1><p>Signalements, décisions et règles de modération.</p></div>
      <div className="admin-moderation-toolbar"><button type="button" className="admin-refresh-button" onClick={() => void refresh()} aria-label="Actualiser les signalements"><RefreshCw size={16} aria-hidden="true"/><span>Actualiser</span></button><button type="button" className="admin-export-button" onClick={() => void exportCsv()}><Download size={14}/> Export CSV</button><button type="button" className="admin-export-button" onClick={() => void cleanClosed()}>Nettoyer les clôturés</button><button type="button" className="admin-create-button" onClick={() => setShowCreate(!showCreate)}><Plus size={15}/> Signaler un contenu</button></div>
    </div>
    {message && <div className="admin-alert admin-alert--error" role="alert">{message}</div>}
    <div className="admin-moderation-stats"><article><span>Signalements</span><strong>{stats?.total ?? '—'}</strong></article><article><span>En attente</span><strong>{stats?.pending ?? '—'}</strong></article>{Object.entries(stats?.byType ?? {}).map(([key,count])=><article key={key}><span>{typeLabels[key as ModerationType] ?? key}</span><strong>{count}</strong></article>)}</div>
    <section className="admin-panel admin-mod-period"><h2>Signalements par mois</h2><div>{Object.entries(stats?.byMonth ?? {}).sort(([a],[b]) => a.localeCompare(b)).slice(-6).map(([month,count])=><span key={month}><small>{month}</small><strong>{count}</strong></span>)}</div></section>
    {showCreate && <form className="admin-panel admin-mod-create" onSubmit={(event)=>void createReport(event)}><h2>Nouveau signalement manuel</h2><div className="admin-mod-form-grid"><label>Type<select name="contentType"><option value="PROGRAM">Programme</option><option value="MESSAGE">Message</option><option value="REVIEW">Avis</option></select></label><label>Titre<input name="contentTitle" required maxLength={180}/></label><label>Auteur (e-mail)<input name="contentAuthor" type="email" maxLength={254}/></label><label>Catégorie<input name="category" list="moderation-categories" required maxLength={30}/><datalist id="moderation-categories">{terms.filter(t=>t.kind==='CATEGORY').map(t=><option key={t.id} value={t.value}/>)}</datalist></label><label>Gravité<select name="severity"><option value="LOW">Faible</option><option value="MEDIUM">Modérée</option><option value="HIGH">Élevée</option><option value="CRITICAL">Critique</option></select></label><label className="admin-mod-wide">Contenu complet<textarea name="contentBody" rows={4} required maxLength={10000}/></label><label className="admin-mod-wide">Motif<textarea name="reason" rows={2} required maxLength={500}/></label></div><button className="admin-create-button" type="submit">Créer le signalement</button></form>}
    <div className="admin-moderation-layout"><section className="admin-panel"><div className="admin-panel-heading"><div><h2>Signalements</h2><p>{reports.length} résultat(s)</p></div></div><div className="admin-moderation-filters"><label>Type<select value={type} onChange={e=>setType(e.target.value)}><option value="">Tous</option><option value="PROGRAM">Programme</option><option value="MESSAGE">Message</option><option value="REVIEW">Avis</option></select></label><label>Statut<select value={status} onChange={e=>setStatus(e.target.value)}><option value="">Tous</option><option value="PENDING">En attente</option><option value="RESOLVED">Traité</option><option value="REJECTED">Rejeté</option></select></label><label>Gravité<select value={severity} onChange={e=>setSeverity(e.target.value)}><option value="">Toutes</option>{(['LOW','MEDIUM','HIGH','CRITICAL'] as ModerationSeverity[]).map(s=><option key={s} value={s}>{labels(s)}</option>)}</select></label></div>
      <div className="admin-moderation-list">{reports.map(report=><button type="button" key={report.id} className={`admin-moderation-row${selected?.id===report.id?' is-selected':''}`} onClick={()=>setSelected(report)}><span className="admin-moderation-row-icon"><ShieldAlert size={17}/></span><span className="admin-moderation-row-copy"><strong>{report.contentTitle}</strong><small>{typeLabels[report.contentType]} · {report.category} · {new Date(report.createdAt).toLocaleDateString('fr-FR')}</small></span><span className={`admin-mod-badge admin-mod-badge--${report.severity.toLowerCase()}`}>{labels(report.severity)}</span><span className="admin-mod-status">{labels(report.status)}</span></button>)}{reports.length===0&&<p className="admin-panel-empty">Aucun signalement pour ces filtres.</p>}</div>
    </section>
    <aside className="admin-panel admin-moderation-detail">{selected?<><div className="admin-panel-heading"><div><h2>{selected.contentTitle}</h2><p>{typeLabels[selected.contentType]} · #{selected.id}</p></div><button className="admin-action-warning" type="button" onClick={()=>void remove(selected.id)} aria-label="Supprimer le signalement"><Trash2 size={15}/></button></div><dl className="admin-mod-details"><dt>Contenu signalé</dt><dd className="admin-mod-content">{selected.contentBody}</dd><dt>Auteur</dt><dd>{selected.contentAuthor ?? 'Inconnu'}</dd><dt>Motif</dt><dd>{selected.reason}</dd><dt>Signalé par</dt><dd>{selected.reportedBy}</dd></dl><div className="admin-mod-controls"><label>Gravité<select value={selected.severity} onChange={e=>void update(selected.id,{severity:e.target.value})}>{(['LOW','MEDIUM','HIGH','CRITICAL'] as ModerationSeverity[]).map(s=><option key={s} value={s}>{labels(s)}</option>)}</select></label><label>Visibilité<select value={selected.visibility} onChange={e=>void update(selected.id,{visibility:e.target.value})}><option value="VISIBLE">Visible</option><option value="HIDDEN">Masqué</option><option value="IN_REVIEW">En révision</option></select></label><label>Assigner à<input type="email" defaultValue={selected.assignedTo??''} onBlur={e=>void update(selected.id,{assignedTo:e.target.value})} placeholder="admin@exemple.fr"/></label><label>Note interne<textarea key={selected.id} defaultValue={selected.internalNote??''} rows={3} onBlur={e=>void update(selected.id,{internalNote:e.target.value})}/></label></div><div className="admin-mod-actions"><button type="button" className="admin-create-button" onClick={()=>void update(selected.id,{status:'RESOLVED',visibility:'VISIBLE',decision:'APPROUVÉ'})}>Approuver</button><button type="button" className="admin-filter-submit" onClick={()=>void update(selected.id,{status:'RESOLVED',visibility:'HIDDEN',decision:'MASQUÉ'})}>Masquer</button><button type="button" className="admin-export-button" onClick={()=>void update(selected.id,{status:'REJECTED',decision:'NON FONDÉ'})}>Rejeter</button><button type="button" className="admin-export-button" onClick={()=>void sanction(selected.id,'WARN')}>Avertir</button><button type="button" className="admin-action-warning" onClick={()=>void sanction(selected.id,'SUSPEND')}>Suspendre le compte</button></div></>:<p className="admin-panel-empty">Sélectionnez un signalement pour consulter son détail et agir.</p>}</aside></div>{selected && <section className="admin-panel admin-mod-history"><h2>Historique du signalement #{selected.id}</h2>{history.map(entry=><p key={entry.id}><strong>{entry.action}</strong> · {entry.details}<small>{entry.adminEmail} · {new Date(entry.occurredAt).toLocaleString('fr-FR')}</small></p>)}{history.length===0&&<small>Aucune action enregistrée.</small>}</section>}
    <section className="admin-panel admin-mod-terms"><div className="admin-panel-heading"><div><h2>Catégories et règles</h2><p>Référentiel des motifs et règles de modération.</p></div></div><form className="admin-mod-term-form" onSubmit={(event)=>void submitTerm(event)}><select value={termKind} onChange={e=>setTermKind(e.target.value as 'CATEGORY'|'RULE')}><option value="CATEGORY">Catégorie</option><option value="RULE">Règle / mot-clé</option></select><input value={newTerm} onChange={e=>setNewTerm(e.target.value)} required maxLength={100} placeholder="Nom ou mot-clé"/><input value={newTermDescription} onChange={e=>setNewTermDescription(e.target.value)} maxLength={500} placeholder="Description (facultative)"/><button className="admin-create-button" type="submit">Ajouter</button></form><ul className="admin-mod-term-list">{terms.map(term=><li key={term.id}><span><strong>{term.value}</strong><small>{term.kind==='RULE'?'Règle':'Catégorie'}{term.description?` · ${term.description}`:''}</small></span><button type="button" aria-label={`Supprimer ${term.value}`} onClick={async()=>{try{await deleteJson<void>(`/admin/moderation/terms/${term.id}`);await refresh()}catch(error){setMessage(errorText(error))}}}><Trash2 size={14}/></button></li>)}</ul></section>
  </section>
}
export default AdminModerationPanel
