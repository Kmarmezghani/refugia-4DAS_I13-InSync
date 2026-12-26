// Page provisoire, à remplacer par la vraie page du microservice.
export default function PageAFaire({ titre, service, dossier }) {
  return (
    <section className="page">
      <h1>{titre}</h1>
      <p>Cette page n'est pas encore disponible.</p>
      <p className="note">Équipe : page de {service}, à créer dans <code>src/pages/{dossier}</code>.</p>
    </section>
  )
}
