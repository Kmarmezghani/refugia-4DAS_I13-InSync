# Refugia · Frontend React

## Lancer

Il faut Node.js 20.19 ou plus récent (ou 22.12 et plus), et les conteneurs Docker de `Backend` démarrés.

```bash
npm install
npm run dev
```

Puis ouvrir http://localhost:3000.

## Client Keycloak à créer une fois

Dans http://localhost:8180/admin, realm `RefugiaKeycloack`, menu Clients, bouton Create client :

| Réglage | Valeur |
|---|---|
| Client ID | `refugia-frontend` |
| Client authentication | Off (client public, sans secret) |
| Standard flow | Coché |
| Direct access grants | Décoché |
| Valid redirect URIs | `http://localhost:3000/*` |
| Valid post logout redirect URIs | `http://localhost:3000/*` |
| Web origins | `http://localhost:3000` |

## Ajouter une page

1. Créer le fichier dans le dossier de son service, par exemple `src/pages/ms6-visites/ListeVisites.jsx`.
2. Dans `src/App.jsx`, importer la page et remplacer `<PageAFaire />` dans la bonne ligne `<Route>`.
3. Si besoin, ajouter un lien dans le menu : `src/components/Layout.jsx`.

La page `src/pages/ms1-animaux/ListeAnimaux.jsx` est commentée et sert de modèle.

## Règles communes

- Appeler l'API avec `api()` de `src/api/client.js` : elle passe par la Gateway et ajoute le jeton.
- Lire la personne connectée avec `useAuth()`.
- Ne jamais écrire de secret dans ce projet : tout y est visible dans le navigateur.
