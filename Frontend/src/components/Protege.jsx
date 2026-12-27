// Entoure une page réservée : <Protege role="CLIENT"><MaPage /></Protege>
// Sans "role", il suffit d'être connecté. La vraie sécurité reste dans les microservices.
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'

export default function Protege({ role, children }) {
  const { etat, connecte, aLeRole, seConnecter } = useAuth()

  if (etat === 'chargement') return <p className="page chargement" role="status">Vérification de la connexion…</p>

  if (!connecte) {
    return (
      <section className="page">
        <h1>Connectez-vous pour continuer</h1>
        <p>Cette page affiche des informations liées à votre compte.</p>
        <button className="bouton" onClick={() => seConnecter()} disabled={etat !== 'pret'}>Se connecter</button>
        <p>Pas encore de compte ? <Link to="/inscription">Créer un compte</Link></p>
      </section>
    )
  }

  if (role && !aLeRole(role)) {
    return (
      <section className="page">
        <h1>Page réservée</h1>
        <p>Votre compte n'a pas le rôle {role}. Changez de compte pour ouvrir cette page.</p>
      </section>
    )
  }

  return children
}
