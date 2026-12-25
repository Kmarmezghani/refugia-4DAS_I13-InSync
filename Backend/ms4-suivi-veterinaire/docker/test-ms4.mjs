ok// Test autonome, avec un projet Compose et des identifiants propres à cette exécution.
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { setTimeout as pause } from 'node:timers/promises';

const cwd = new URL('../', import.meta.url);
const project = 'ms4-test-' + randomUUID().slice(0, 8);
const env = { ...process.env, MS4_TEST_DB: randomUUID(), MS4_TEST_RABBIT: randomUUID(), MS4_TEST_LOGIN: randomUUID() };
const api = 'http://127.0.0.1:18040';
const realm = 'http://127.0.0.1:18180/realms/ms4-test';
const rabbit = 'http://127.0.0.1:15674/api';
const basic = 'Basic ' + Buffer.from('ms4:' + env.MS4_TEST_RABBIT).toString('base64');

function compose(...args) {
    return execFileSync('docker', ['compose', '-p', project, '-f', 'compose.test.yml', ...args],
        { cwd, env, encoding: 'utf8', stdio: ['ignore', 'pipe', 'inherit'] }).trim();
}

async function attendre(nom, condition) {
    const limite = Date.now() + 150000;
    while (Date.now() < limite) {
        if (await condition()) return;
        await pause(2000);
    }
    throw new Error('Délai dépassé pour ' + nom);
}

async function disponible(url) {
    try {
        return (await fetch(url, { signal: AbortSignal.timeout(3000) })).ok;
    } catch {
        return false;
    }
}

async function jeton(username) {
    const res = await fetch(realm + '/protocol/openid-connect/token', {
        method: 'POST',
        body: new URLSearchParams({ grant_type: 'password', client_id: 'ms4-test', username, password: env.MS4_TEST_LOGIN })
    });
    assert.equal(res.status, 200, 'Connexion Keycloak ' + username);
    return 'Bearer ' + (await res.json()).access_token;
}

async function requete(method, url, authorization, body, statut) {
    const res = await fetch(url, {
        method, headers: { authorization, 'Content-Type': 'application/json' },
        body: body === undefined ? undefined : JSON.stringify(body)
    });
    assert.equal(res.status, statut, method + ' ' + url + ' : HTTP ' + res.status + ' au lieu de ' + statut);
    return res;
}

async function verifier() {
    await attendre('Keycloak', () => disponible(realm + '/.well-known/openid-configuration'));
    await attendre('MS4', () => disponible(api + '/actuator/health'));
    const veto = await jeton('veto');
    const accueil = await jeton('accueil');
    const rappels = api + '/api/vet/vaccinations/reminders';
    assert.equal((await fetch(rappels)).status, 401);
    await requete('GET', rappels, accueil, undefined, 200);
    await requete('POST', api + '/api/vet/records', accueil, { animalId: 12 }, 403);
    console.log('Keycloak OK : accès anonyme refusé, accueil en lecture seule.');

    const types = ['consultation.enregistree', 'vaccination.rappel'];
    await requete('PUT', rabbit + '/queues/%2F/test-ms4', basic, { durable: true, auto_delete: false, arguments: {} }, 201);
    for (const routing_key of types) {
        await requete('POST', rabbit + '/bindings/%2F/e/refuge.events/q/test-ms4', basic, { routing_key, arguments: {} }, 201);
    }

    const collection = JSON.parse(readFileSync(new URL('postman/MS4.postman_collection.json', cwd), 'utf8'));
    const date = (jours) => new Date(Date.now() + jours * 86400000).toISOString().slice(0, 10);
    const vars = { gateway: api, animalId: 12, jour: date(0), demain: date(1) };
    const ids = { records: 'dossierId', consultations: 'consultationId', vaccinations: 'vaccinationId', treatments: 'traitementId' };
    const remplacer = s => s.replace(/\{\{(\w+)\}\}/g, (_, cle) => vars[cle]);
    assert.equal(collection.item.length, 14);
    for (const { request } of collection.item) {
        const url = remplacer(request.url);
        assert.ok(url.startsWith(api + '/api/vet/'));
        const body = request.body && JSON.parse(remplacer(request.body.raw));
        const creation = request.method === 'POST';
        const res = await requete(request.method, url, veto, body, creation ? 201 : 200);
        const data = await res.json();
        if (creation) vars[ids[url.split('/').at(-1)]] = data.id;
    }
    console.log('MS4 OK : 14 requêtes HTTP avec le compte vétérinaire.');
    const messages = [];
    await attendre('RabbitMQ', async () => {
        const res = await requete('POST', rabbit + '/queues/%2F/test-ms4/get', basic,
            { count: 10, ackmode: 'ack_requeue_false', encoding: 'auto', truncate: 10000 }, 200);
        messages.push(...await res.json());
        return messages.length >= 2;
    });
    assert.deepEqual(messages.map(m => m.routing_key).sort(), types);
    const enveloppes = messages.map(m => JSON.parse(m.payload));
    assert.equal(new Set(enveloppes.map(e => e.eventId)).size, 2);
    for (const [i, e] of enveloppes.entries()) {
        assert.equal(e.eventType, messages[i].routing_key);
        assert.equal(e.data.animalId, vars.animalId);
        if (e.eventType === types[0]) assert.equal(e.data.consultationId, vars.consultationId);
        else assert.equal(e.data.dateRappel, vars.demain);
    }
    console.log('RabbitMQ OK : ' + types.join(', '));
    const sql = ['dossier_medical', 'consultation', 'vaccination', 'traitement', 'evenement_veterinaire']
        .map(table => '(select count(*) from ' + table + ')').join(',');
    assert.equal(compose('exec', '-T', 'postgres', 'psql', '-U', 'postgres', '-d', 'veterinaire_db', '-Atc', 'select ' + sql), '1|1|1|1|0');
    console.log('PostgreSQL OK : quatre enregistrements, aucun événement en attente.');
}

console.log('Projet Docker temporaire : ' + project);
try {
    compose('up', '-d', '--build');
    await verifier();
} finally {
    compose('down', '--volumes');
}
