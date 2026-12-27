import { execFileSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { appendFileSync, readFileSync } from 'node:fs';
import { createInterface } from 'node:readline/promises';
import { fileURLToPath } from 'node:url';

const cwd = fileURLToPath(new URL('../../', import.meta.url));
const env = new URL('../../.env', import.meta.url);
const contenu = readFileSync(env, 'utf8');
execFileSync('git', ['check-ignore', '-q', '.env'], { cwd });
if (/^\s*(?:export\s+)?MS4_MAIL_/m.test(contenu)) {
  throw new Error('Configuration MS4 déjà présente. Vérifiez Backend/.env.');
}

const saisie = createInterface({ input: process.stdin, output: process.stdout });
const email = (await saisie.question('Votre adresse e-mail Refugia ? ')).trim().toLowerCase();
saisie.close();
if (!/^[a-z0-9._+-]+@[a-z0-9.-]+\.[a-z]{2,}$/.test(email)) throw new Error('Adresse invalide.');

// psql échappe la variable comme une chaîne SQL. Aucun autre profil n’est lu.
const compte = execFileSync('docker', ['compose', 'exec', '-T', 'postgres', 'psql',
  '-XAtq', '-U', 'postgres', '-d', 'user_db', '-v', 'ON_ERROR_STOP=1', '-v', 'adresse=' + email], {
  cwd, encoding: 'utf8',
  input: "SELECT keycloak_id FROM utilisateur WHERE email = :'adresse' AND statut = 'ACTIF' AND pref_notifications_email;\n"
}).trim();
if (!/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(compte)) {
  throw new Error('Vérifiez le compte et activez les notifications par e-mail dans Mon compte.');
}
appendFileSync(env, [
  '', 'MS4_MAIL_COMPTE=' + compte, 'MS4_MAIL_ADRESSE=' + email,
  'MS4_MAIL_CLE=' + randomBytes(32).toString('hex'), ''
].join('\n'));
console.log('Compte configuré dans Backend/.env. Recréez MS8, MS7 et MS4.');
