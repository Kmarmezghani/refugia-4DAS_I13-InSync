import { Link } from 'react-router-dom'

export default function Introuvable() {
  return (
    <section className="page">
      <h1>Cette page n'existe pas</h1>
      <p>L'adresse est peut-être mal écrite.</p>
      <Link className="bouton" to="/">Revenir à l'accueil</Link>
    </section>
  )
}
