// Réglages de connexion à Keycloak. Aucun secret ici : le client "refugia-frontend" est public (PKCE).
import Keycloak from 'keycloak-js'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'RefugiaKeycloack',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT || 'refugia-frontend',
})

// Au chargement, on regarde si la personne est déjà connectée, sans l'obliger à se connecter.
export const demarrage = keycloak.init({
  onLoad: 'check-sso',
  silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
  pkceMethod: 'S256',
  checkLoginIframe: false,
  messageReceiveTimeout: 5000,
})

export default keycloak
