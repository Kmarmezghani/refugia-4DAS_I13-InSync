// Outils communs aux pages de MS5 : libellés, formats et liste des animaux (MS1).
import { useEffect, useState } from 'react'
import { api } from '../../api/client.js'

export const STATUTS_DON = {
    EN_ATTENTE: 'En attente de paiement',
    VALIDE: 'Payé',
    ANNULE: 'Annulé',
}

export const STATUTS_PARRAINAGE = {
    ACTIF: 'Actif',
    SUSPENDU: 'Suspendu',
    TERMINE: 'Terminé',
}

export const MODES_PAIEMENT = {
    CARTE: 'Carte bancaire',
    VIREMENT: 'Virement',
    ESPECES: 'Espèces',
}

export function montant(valeur) {
    if (valeur === null || valeur === undefined) return ''
    return `${Number(valeur).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DT`
}

// Accepte "2026-12-25" (LocalDate) ou "2026-12-25T15:46:48" (LocalDateTime).
export function dateEnFrancais(valeur) {
    if (!valeur) return ''
    const [annee, mois, jour] = String(valeur).slice(0, 10).split('-').map(Number)
    return new Date(annee, mois - 1, jour).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })
}

// Date du jour au format attendu par le backend : "AAAA-MM-JJ".
export function dateIso(date) {
    const mois = String(date.getMonth() + 1).padStart(2, '0')
    const jour = String(date.getDate()).padStart(2, '0')
    return `${date.getFullYear()}-${mois}-${jour}`
}

// Charge les animaux de MS1 une fois, pour les listes de choix et pour afficher leur nom.
export function useAnimaux() {
    const [animaux, setAnimaux] = useState([])

    useEffect(() => {
        let actif = true
        api('/api/animaux?page=0&size=100')
            .then((resultat) => actif && setAnimaux(resultat?.content ?? []))
            .catch(() => actif && setAnimaux([]))
        return () => { actif = false }
    }, [])

    function nomAnimal(id) {
        if (id === null || id === undefined) return 'Le refuge'
        const animal = animaux.find((a) => a.id === id)
        return animal ? animal.nom : `Animal n°${id}`
    }

    return { animaux, nomAnimal }
}
