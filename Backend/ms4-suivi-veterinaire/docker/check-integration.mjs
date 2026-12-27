// Contrôle en lecture seule de la pile commune. Le jeton arrive sur l'entrée standard.
import { readFileSync } from 'node:fs';

const gateway = 'http://localhost:8085';
const animalId = Number(process.argv[2]);
if (process.stdin.isTTY || !Number.isSafeInteger(animalId) || animalId < 1) {
    console.error("Fournir un identifiant d'animal MS1 et un jeton sur l'entrée standard (voir README).");
    process.exit(1);
}
const token = readFileSync(0, 'utf8').trim();
let claims;
try {
    claims = JSON.parse(Buffer.from(token.split('.')[1], 'base64url'));
    if (!/^[\w-]+$/.test(claims.sub ?? '')) throw new Error();
} catch {
    console.error("Jeton d'accès illisible. Fournir le JWT brut, sans préfixe Bearer.");
    process.exit(1);
}

async function verifier(service, chemin, valide, authentifie = true) {
    try {
        const res = await fetch(gateway + chemin, {
            headers: authentifie ? { Authorization: 'Bearer ' + token } : {},
            redirect: 'error',
            signal: AbortSignal.timeout(10000)
        });
        if (res.status !== 200) throw new Error('HTTP ' + res.status);
        const donnees = await res.json().catch(() => null);
        if (!valide(donnees)) throw new Error('réponse inattendue');
        console.log('OK', service);
    } catch (err) {
        console.error('Échec', service, err.message);
        process.exitCode = 1;
    }
}

await verifier('Gateway et Swagger MS4', '/docs/ms4/v3/api-docs',
    doc => doc?.paths?.['/api/vet/records']?.post, false);
await verifier('MS8 · compte actif', '/api/utilisateurs/keycloak/' + claims.sub,
    profil => profil?.keycloakId === claims.sub && profil.statut === 'ACTIF');
await verifier('MS1 · animal', '/api/animaux/' + animalId, animal => animal?.id === animalId);
await verifier('MS4 · rappels', '/api/vet/vaccinations/reminders', Array.isArray);
await verifier('MS7 · notifications', '/api/notifications/moi?size=1', page => Array.isArray(page?.content));

// Diagnostic uniquement. L'autorisation réelle reste vérifiée par le serveur à chaque écriture.
const roles = claims.realm_access?.roles ?? [];
const veterinaire = Array.isArray(claims.groups) &&
    claims.groups.some(g => g === 'veterinaire' || g === '/veterinaire');
if (!roles.includes('ADMIN') && !(roles.includes('PERSONNEL') && veterinaire)) {
    console.error("Droits d'écriture MS4 absents. Vérifier le rôle PERSONNEL et le groupe veterinaire.");
    process.exitCode = 1;
}
