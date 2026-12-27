// Copie ponctuelle de la base locale de développement. Arrêter MS4 avant de lancer ce script.
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';

const tables = {
    dossier_medical: ['id', 'animal_id', 'numero_dossier', 'date_ouverture', 'notes_generales'],
    consultation: ['id', 'dossier_id', 'date_consultation', 'motif', 'diagnostic', 'poids', 'temperature', 'remarques'],
    vaccination: ['id', 'dossier_id', 'vaccin', 'date_vaccination', 'date_rappel', 'rappel_publie', 'statut'],
    traitement: ['id', 'dossier_id', 'medicament', 'posologie', 'date_debut', 'date_fin', 'statut'],
    evenement_veterinaire: ['id', 'event_type', 'enveloppe'],
};
const noms = Object.keys(tables);

function compose(args, input = '') {
    return execFileSync('docker', ['compose', ...args], {
        cwd: new URL('../../', import.meta.url), input, encoding: 'utf8',
        maxBuffer: 32 * 1024 * 1024, stdio: ['pipe', 'pipe', 'inherit'],
    }).trim();
}

function mysql(sql) {
    return compose(['exec', '-T', 'mysql', 'sh', '-c',
        'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 -BN'], sql);
}

// Ne pas interpoler les notes ou autres textes libres dans les chaînes SQL.
function valeur(v) {
    if (v === null) return 'NULL';
    if (typeof v === 'boolean') return v ? '1' : '0';
    if (typeof v === 'number' && Number.isFinite(v)) return String(v);
    if (typeof v !== 'string') throw new Error('Valeur source non prise en charge.');
    return "CONVERT(X'" + Buffer.from(v).toString('hex') + "' USING utf8mb4)";
}

if (compose(['ps', '--status', 'running', '-q', 'ms4-suivi-veterinaire'])) {
    throw new Error('Arrêter ms4-suivi-veterinaire avant la copie.');
}
const requetes = noms.map(nom =>
    'SELECT row_to_json(t) FROM (SELECT ' + tables[nom].join(',') + ' FROM ' + nom + ' ORDER BY id) t;');
const source = compose(['exec', '-T', 'postgres', 'psql', '-XqAt', '-v', 'ON_ERROR_STOP=1',
    '-U', 'postgres', '-d', 'veterinaire_db'],
    'BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;\n' +
    requetes.map((sql, i) => "SELECT '" + noms[i] + "';\n" + sql).join('\n') + '\nCOMMIT;');

const lignes = Object.fromEntries(noms.map(n => [n, []]));
let table;
for (const ligne of source.split(/\r?\n/)) {
    if (noms.includes(ligne)) table = ligne;
    else lignes[table].push(JSON.parse(ligne));
}
if (table !== noms.at(-1)) throw new Error('Lecture PostgreSQL incomplète.');
const schema = readFileSync(new URL('../src/main/resources/schema.sql', import.meta.url), 'utf8');
mysql('CREATE DATABASE IF NOT EXISTS veterinaire_db CHARACTER SET utf8mb4; USE veterinaire_db;\n' + schema);
const compter = () => mysql('USE veterinaire_db; SELECT ' +
    noms.map(n => '(SELECT COUNT(*) FROM ' + n + ')').join(',') + ';').split('\t').map(Number);
if (compter().some(n => n !== 0)) throw new Error('Destination non vide. Aucune donnée remplacée.');

const commandes = ['USE veterinaire_db;', 'START TRANSACTION;'];
for (const nom of noms) {
    for (const row of lignes[nom]) {
        if (!Number.isSafeInteger(row.id)) throw new Error('Identifiant trop grand.');
        const values = tables[nom].map(c => valeur(row[c]));
        commandes.push('INSERT INTO ' + nom + ' (' + tables[nom].join(',') + ') VALUES (' + values.join(',') + ');');
    }
}
commandes.push('COMMIT;');
mysql(commandes.join('\n'));
const comptes = compter();
for (const [i, nom] of noms.entries()) {
    if (comptes[i] !== lignes[nom].length) throw new Error('Vérifier la copie de ' + nom);
    console.log(nom, comptes[i]);
}
console.log('Copie vérifiée. Les données PostgreSQL restent intactes.');
