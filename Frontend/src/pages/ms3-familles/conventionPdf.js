import keycloak from '../../auth/keycloak.js'

export async function telechargerConvention(placementId) {
    if (keycloak?.updateToken) {
        await keycloak.updateToken(30).catch(() => {})
    }
    const headers = keycloak?.token ? { Authorization: `Bearer ${keycloak.token}` } : {}
    const reponse = await fetch(`/api/placements/${placementId}/convention`, { headers })

    if (!reponse.ok) {
        throw new Error(`Impossible de générer la convention (HTTP ${reponse.status}).`)
    }

    const blob = await reponse.blob()
    const url = URL.createObjectURL(blob)
    const lien = document.createElement('a')
    lien.href = url
    lien.download = `convention-accueil-${placementId}.pdf`
    document.body.appendChild(lien)
    lien.click()
    lien.remove()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
}