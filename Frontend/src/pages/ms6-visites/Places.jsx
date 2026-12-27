// Les places d'un créneau : un rond par place (plein = libre). Au-delà de 8 places, on écrit le nombre.
export default function Places({ libres, capacite }) {
    const texte = `${libres} place${libres > 1 ? 's' : ''} libre${libres > 1 ? 's' : ''} sur ${capacite}`
    if (capacite > 8) return <span className="v-places">{texte}</span>
    return (
        <span className="v-places" role="img" aria-label={texte}>
            {Array.from({ length: capacite }, (_, i) => <i key={i} className={i < libres ? 'libre' : ''} />)}
        </span>
    )
}
