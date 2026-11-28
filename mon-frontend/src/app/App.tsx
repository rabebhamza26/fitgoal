import HomePage from '../pages/HomePage'
import InscriptionPage from '../pages/InscriptionPage'
import ConnexionPage from '../pages/ConnexionPage'
import AuthGuard from './AuthGuard'
import GuestGuard from './GuestGuard'
import DashboardPage from '../pages/DashboardPage'
import AdminDashboardPage from '../pages/AdminDashboardPage'
import CoachDashboardPage from '../pages/CoachDashboardPage'
import ClientDashboardPage from '../pages/ClientDashboardPage'

function App() {
  if (window.location.pathname === '/inscription') {
    return (
      <GuestGuard>
        <InscriptionPage />
      </GuestGuard>
    )
  }

  if (window.location.pathname === '/connexion') {
    return (
      <GuestGuard>
        <ConnexionPage />
      </GuestGuard>
    )
  }

  if (window.location.pathname === '/dashboard') {
    return (
      <AuthGuard>
        {(user) => user.role === 'ADMIN'
          ? <AdminDashboardPage name={user.name} permissions={[...new Set(['ROLE_ADMIN', ...(user.permissions ?? [])])]} />
          : user.role === 'COACH'
            ? <CoachDashboardPage name={user.name} />
            : user.role === 'CLIENT'
              ? <ClientDashboardPage name={user.name} />
              : <DashboardPage name={user.name} role={user.role} />}
      </AuthGuard>
    )
  }

  return <HomePage />
}

export default App
