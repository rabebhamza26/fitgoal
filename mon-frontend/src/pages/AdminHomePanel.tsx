import { useEffect, useState } from 'react'
import { Plus, Save, Trash2 } from 'lucide-react'
import { getJson, putJson } from '../services/api'
import type { HomePageData } from '../types/home'

function AdminHomePanel() {
  const [content, setContent] = useState<HomePageData | null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    getJson<HomePageData>('/admin/home')
      .then(setContent)
      .catch((cause: unknown) => setError(cause instanceof Error ? cause.message : 'Impossible de charger la page d’accueil.'))
      .finally(() => setLoading(false))
  }, [])

  function updateHero(key: keyof HomePageData['hero'], value: string) {
    setContent((current) => current ? { ...current, hero: { ...current.hero, [key]: value } } : current)
  }

  function updateStats(key: keyof HomePageData['stats'], value: number) {
    setContent((current) => current ? { ...current, stats: { ...current.stats, [key]: value } } : current)
  }

  function updateItem<K extends 'services' | 'coaches' | 'testimonials' | 'plans'>(key: K, id: number, patch: Partial<HomePageData[K][number]>) {
    setContent((current) => current ? {
      ...current,
      [key]: current[key].map((item) => item.id === id ? { ...item, ...patch } : item),
    } : current)
  }

  function removeItem<K extends 'services' | 'coaches' | 'testimonials' | 'plans'>(key: K, id: number) {
    setContent((current) => current ? { ...current, [key]: current[key].filter((item) => item.id !== id) } : current)
  }

  function nextId(items: Array<{ id: number }>) { return Math.max(0, ...items.map((item) => item.id)) + 1 }

  async function save() {
    if (!content) return
    setError('')
    setNotice('')
    setSaving(true)
    try {
      setContent(await putJson<HomePageData>('/admin/home', content))
      setNotice('La page d’accueil a été mise à jour.')
    } catch (cause: unknown) {
      setError(cause instanceof Error ? cause.message : 'Impossible d’enregistrer les modifications.')
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <section className="admin-main admin-home-editor"><p>Chargement du contenu…</p></section>
  if (!content) return <section className="admin-main admin-home-editor"><div className="admin-alert admin-alert--error" role="alert">{error || 'Le contenu de la page d’accueil est indisponible.'}</div></section>

  return <section className="admin-main admin-home-editor">
    <div className="admin-title-row"><div><h1>Page d’accueil</h1><p>Modifiez les contenus visibles sur le site, puis enregistrez vos changements.</p></div><button className="admin-create-button" type="button" onClick={() => void save()} disabled={saving}><Save size={16}/>{saving ? 'Enregistrement…' : 'Enregistrer'}</button></div>
    {error && <div className="admin-alert admin-alert--error" role="alert">{error}</div>}
    {notice && <div className="admin-alert admin-alert--success" role="status">{notice}</div>}

    <section className="admin-panel admin-home-card"><h2>Bannière principale</h2><div className="admin-home-fields">
      <label>Badge<input value={content.hero.badge} onChange={(event) => updateHero('badge', event.target.value)}/></label>
      <label>Titre<input value={content.hero.title} onChange={(event) => updateHero('title', event.target.value)}/></label>
      <label>Texte mis en évidence<input value={content.hero.highlight} onChange={(event) => updateHero('highlight', event.target.value)}/></label>
      <label className="admin-home-wide">Description<textarea rows={3} value={content.hero.description} onChange={(event) => updateHero('description', event.target.value)}/></label>
    </div></section>

    <section className="admin-panel admin-home-card"><h2>Chiffres clés</h2><div className="admin-home-fields">
      <label>Membres actifs<input type="number" min="0" value={content.stats.members} onChange={(event) => updateStats('members', Number(event.target.value))}/></label>
      <label>Note moyenne<input type="number" min="0" max="5" step="0.1" value={content.stats.averageRating} onChange={(event) => updateStats('averageRating', Number(event.target.value))}/></label>
      <label>Satisfaction (%)<input type="number" min="0" max="100" value={content.stats.satisfaction} onChange={(event) => updateStats('satisfaction', Number(event.target.value))}/></label>
    </div></section>

    <section className="admin-panel admin-home-card admin-home-list"><div className="admin-home-list-heading"><div><h2>Services</h2><p>Présentez les services proposés sur la page.</p></div><button type="button" className="admin-export-button" onClick={() => setContent({ ...content, services: [...content.services, { id: nextId(content.services), icon: 'dumbbell', title: '', description: '' }] })}><Plus size={15}/>Ajouter</button></div>
      {content.services.map((item) => <article className="admin-home-item" key={item.id}><label>Nom<input value={item.title} onChange={(event) => updateItem('services', item.id, { title: event.target.value })}/></label><label>Icône<input value={item.icon} onChange={(event) => updateItem('services', item.id, { icon: event.target.value })}/></label><label className="admin-home-wide">Description<textarea rows={2} value={item.description} onChange={(event) => updateItem('services', item.id, { description: event.target.value })}/></label><button className="admin-action-warning admin-home-delete" type="button" onClick={() => removeItem('services', item.id)} aria-label={`Supprimer le service ${item.title || item.id}`}><Trash2 size={15}/></button></article>)}
    </section>

    <section className="admin-panel admin-home-card admin-home-list"><div className="admin-home-list-heading"><div><h2>Coachs mis en avant</h2><p>Les profils visibles sur la page d’accueil.</p></div><button type="button" className="admin-export-button" onClick={() => setContent({ ...content, coaches: [...content.coaches, { id: nextId(content.coaches), name: '', photoUrl: '', rating: 5, role: '', specialty: '', description: '', diplomas: [] }] })}><Plus size={15}/>Ajouter</button></div>
      {content.coaches.map((item) => <article className="admin-home-item" key={item.id}><label>Nom<input value={item.name} onChange={(event) => updateItem('coaches', item.id, { name: event.target.value })}/></label><label>Photo (URL)<input value={item.photoUrl} onChange={(event) => updateItem('coaches', item.id, { photoUrl: event.target.value })}/></label><label>Fonction<input value={item.role} onChange={(event) => updateItem('coaches', item.id, { role: event.target.value })}/></label><label>Spécialité<input value={item.specialty} onChange={(event) => updateItem('coaches', item.id, { specialty: event.target.value })}/></label><label>Note<input type="number" min="0" max="5" step="0.1" value={item.rating} onChange={(event) => updateItem('coaches', item.id, { rating: Number(event.target.value) })}/></label><label>Diplômes (un par ligne)<textarea rows={3} value={item.diplomas.join('\n')} onChange={(event) => updateItem('coaches', item.id, { diplomas: event.target.value.split('\n').map((value) => value.trim()).filter(Boolean) })}/></label><label className="admin-home-wide">Description<textarea rows={2} value={item.description} onChange={(event) => updateItem('coaches', item.id, { description: event.target.value })}/></label><button className="admin-action-warning admin-home-delete" type="button" onClick={() => removeItem('coaches', item.id)} aria-label={`Supprimer le coach ${item.name || item.id}`}><Trash2 size={15}/></button></article>)}
    </section>

    <section className="admin-panel admin-home-card admin-home-list"><div className="admin-home-list-heading"><div><h2>Témoignages</h2><p>Ajoutez ou corrigez les avis affichés sur la page.</p></div><button type="button" className="admin-export-button" onClick={() => setContent({ ...content, testimonials: [...content.testimonials, { id: nextId(content.testimonials), photoUrl: '', goal: '', duration: '', result: '', quote: '', name: '', age: 0 }] })}><Plus size={15}/>Ajouter</button></div>
      {content.testimonials.map((item) => <article className="admin-home-item" key={item.id}><label>Nom<input value={item.name} onChange={(event) => updateItem('testimonials', item.id, { name: event.target.value })}/></label><label>Photo (URL)<input value={item.photoUrl} onChange={(event) => updateItem('testimonials', item.id, { photoUrl: event.target.value })}/></label><label>Objectif<input value={item.goal} onChange={(event) => updateItem('testimonials', item.id, { goal: event.target.value })}/></label><label>Durée<input value={item.duration} onChange={(event) => updateItem('testimonials', item.id, { duration: event.target.value })}/></label><label>Résultat<input value={item.result} onChange={(event) => updateItem('testimonials', item.id, { result: event.target.value })}/></label><label>Âge<input type="number" min="0" value={item.age} onChange={(event) => updateItem('testimonials', item.id, { age: Number(event.target.value) })}/></label><label className="admin-home-wide">Témoignage<textarea rows={3} value={item.quote} onChange={(event) => updateItem('testimonials', item.id, { quote: event.target.value })}/></label><button className="admin-action-warning admin-home-delete" type="button" onClick={() => removeItem('testimonials', item.id)} aria-label={`Supprimer le témoignage ${item.name || item.id}`}><Trash2 size={15}/></button></article>)}
    </section>

    <section className="admin-panel admin-home-card admin-home-list"><div className="admin-home-list-heading"><div><h2>Offres</h2><p>Gérez les forfaits présentés aux visiteurs.</p></div><button type="button" className="admin-export-button" onClick={() => setContent({ ...content, plans: [...content.plans, { id: nextId(content.plans), highlighted: false, name: '', description: '', priceMonthly: 0, features: [] }] })}><Plus size={15}/>Ajouter</button></div>
      {content.plans.map((item) => <article className="admin-home-item" key={item.id}><label>Nom<input value={item.name} onChange={(event) => updateItem('plans', item.id, { name: event.target.value })}/></label><label>Prix mensuel (€)<input type="number" min="0" value={item.priceMonthly} onChange={(event) => updateItem('plans', item.id, { priceMonthly: Number(event.target.value) })}/></label><label className="admin-home-wide">Description<input value={item.description} onChange={(event) => updateItem('plans', item.id, { description: event.target.value })}/></label><label className="admin-home-wide">Avantages (un par ligne)<textarea rows={3} value={item.features.join('\n')} onChange={(event) => updateItem('plans', item.id, { features: event.target.value.split('\n').map((value) => value.trim()).filter(Boolean) })}/></label><label className="admin-home-checkbox"><input type="checkbox" checked={item.highlighted} onChange={(event) => updateItem('plans', item.id, { highlighted: event.target.checked })}/> Mettre en avant</label><button className="admin-action-warning admin-home-delete" type="button" onClick={() => removeItem('plans', item.id)} aria-label={`Supprimer l’offre ${item.name || item.id}`}><Trash2 size={15}/></button></article>)}
    </section>
  </section>
}

export default AdminHomePanel
