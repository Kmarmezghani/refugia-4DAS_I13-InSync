# MS4 · Suivi vétérinaire

Service Spring Boot 3.5 pour le suivi vétérinaire de Refugia. L'application utilise Java 17 et MySQL 8.4. Elle écoute sur le port `8040`.

## Correction et annulation des soins

Les personnes autorisées à saisir des soins peuvent corriger leurs détails depuis le dossier. La modification d’un traitement conserve son statut. Seul un compte ADMIN peut annuler un soin, avec un motif obligatoire. Le soin est retiré des listes, du PDF et des statistiques. La base conserve l’entrée et la trace de l’annulation dans `annulation_soin`. L’annulation d’une vaccination arrête ses prochains rappels et retire les rappels encore en attente dans MS4 qui sont liés à cette vaccination.

## Courriels vétérinaires locaux

Les notifications du personnel restent visibles dans Refugia. Les courriels sont désactivés par défaut.
Pour activer un seul compte, vérifier les préférences dans **Mon compte**, les paramètres SMTP
`MAIL_USERNAME` et `MAIL_PASSWORD` dans `Backend/.env` et le démarrage de PostgreSQL.
Depuis `Backend`, exécuter une fois le script puis reconstruire les services concernés.

```bash
node ms4-suivi-veterinaire/database/activer-courriels.mjs
docker compose --parallel 1 up -d --build --no-deps ms8-utilisateurs ms7-notifications ms4-suivi-veterinaire
```

Le script ajoute l’identifiant Keycloak, l’adresse du compte et une clé aléatoire dans le fichier
local ignoré par Git. Ne jamais partager ce fichier. MS4 associe uniquement les nouvelles consultations
et vaccinations saisies par ce compte. Les rappels passent à 8 h (heure du serveur) par défaut,
pour les échéances du jour à J+7 inclus. Les anciennes vaccinations restent sans destinataire.

MS7 vérifie auprès de MS8 que le compte est actif, que son adresse correspond et que les courriels
sont autorisés. En cas d’indisponibilité de MS8 ou du serveur SMTP, la notification interne reste
disponible et le courriel ne fait pas l’objet d’une nouvelle tentative. Pour désactiver uniquement
cette intégration, retirer les trois lignes `MS4_MAIL_*` du fichier local et recréer les trois services.

## Tests

Depuis ce dossier, avec `JAVA_HOME` pointant vers un JDK 17, lancer la commande PowerShell suivante.

```powershell
.\mvnw.cmd test
```

Les tests activent le profil `test`, qui utilise une base H2 en mémoire en mode MySQL. Ils vérifient le démarrage, Swagger et les parcours des dossiers médicaux, des consultations, des vaccinations et des traitements.

## Démarrage local

Créer une base MySQL 8.4 avec un utilisateur autorisé à y créer des tables. MS4 initialise les tables `dossier_medical`, `consultation`, `vaccination`, `traitement` et `evenement_veterinaire` au démarrage. L'URL par défaut est `jdbc:mysql://localhost:3306/veterinaire_db`. Définir `MS4_DB_URL` si la base utilise une autre URL.

```powershell
$env:MS4_DB_USER = Read-Host 'Utilisateur MySQL'
$motDePasse = Read-Host 'Mot de passe MySQL' -AsSecureString
$env:MS4_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $motDePasse).Password
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Accès via Keycloak et la Gateway

Suivre le [guide Keycloak](../../Keycloak/README.md). Docker Compose lit `Backend/.env` pour MS8 et la messagerie de MS7. Garder ce fichier hors de Git. La valeur de `KEYCLOAK_CLIENT_SECRET` doit correspondre au client `ms8-utilisateurs` du realm local. MS4 vérifie les JWT avec la clé publique du realm et n'utilise aucun secret client.

1. Démarrer Keycloak, Eureka, la Gateway, MySQL, PostgreSQL (MS1 et MS8), RabbitMQ, MS1, MS7 et MS8. Lancer MS4 avec le profil `eureka` ci-dessous. Le profil `dev` simule MS1 et ne permet pas de valider son intégration.
2. Ouvrir [Swagger via la Gateway](http://localhost:8085/swagger-ui.html). Créer son compte via MS8, puis lui attribuer le rôle de realm `PERSONNEL` dans Keycloak.
3. Sélectionner **MS4 Suivi veterinaire**, cliquer sur **Authorize** et utiliser son e-mail, son mot de passe, le client `gateway` et le secret local de ce client. Se reconnecter après tout changement de rôle.

### Droits sur `/api/vet/**`

| Compte | GET | POST et PATCH |
| --- | --- | --- |
| Sans jeton valide | 401 | 401 |
| CLIENT seul | 403 | 403 |
| PERSONNEL | Autorisé | 403 |
| PERSONNEL membre de `veterinaire` | Autorisé | Autorisé |
| ADMIN | Autorisé | Autorisé |

Pour les comptes humains, la Gateway interroge MS8 sur `/api/utilisateurs/keycloak/{id}` avant de transmettre une requête authentifiée à MS4. Un compte absent ou inactif donne un refus `403`. Si MS8 est indisponible, la Gateway renvoie `503`. MS4 vérifie ensuite le JWT, les rôles de `realm_access.roles` et le tableau `groups`.

Un realm déjà importé dans un volume Keycloak conserve sa configuration. Vérifier ces éléments dans `RefugiaKeycloack` sans supprimer le volume.

1. Dans **Groups**, créer si nécessaire le groupe racine `veterinaire`. Y ajouter uniquement les comptes PERSONNEL habilités.
2. Pour chacun des clients `gateway` (Swagger) et `refugia-frontend` (React), ouvrir **Client scopes** puis le scope dédié au client et vérifier la présence d'un mapper **Group Membership**. S'il manque, l'ajouter avec `groups` comme nom de claim et activer **Add to access token**. MS4 accepte `veterinaire` et `/veterinaire`.
3. Se reconnecter pour renouveler le jeton. Sans le groupe, le personnel conserve uniquement la lecture.

### Interface React

Le bilan du refuge utilise `GET /api/vet/statistics`, accessible à PERSONNEL et ADMIN. Il compte les dossiers, les consultations, les traitements en cours et les rappels de vaccination. Les rappels proches vont d’aujourd’hui à J+7 inclus. Les rappels antérieurs à aujourd’hui sont en retard.

Les rappels affichent le nom fourni par MS1 ou le numéro de l’animal si MS1 est indisponible. Dans un dossier, **Imprimer le dossier / PDF** regroupe les notes enregistrées et les trois historiques. Choisir **Enregistrer au format PDF** dans la fenêtre d’impression pour conserver une copie.

Sur un nouveau volume, le realm partagé fournit le client public `refugia-frontend` et le groupe `veterinaire`. Sur un volume existant, créer le client si nécessaire en suivant le [guide du frontend](../../Frontend/README.md) puis vérifier le mapper ci-dessus. Aucune appartenance au groupe n'est attribuée automatiquement.

Depuis `Frontend`, exécuter `npm ci` puis `npm run dev`. Ouvrir [Suivi vétérinaire](http://localhost:3000/gestion/veterinaire). Rechercher un animal par nom ou par race, ou accéder à son dossier depuis un rappel. Les dossiers des animaux adoptés restent accessibles avec le filtre **Adoptés**.

## Découverte de service avec Eureka

Le profil `eureka` active l'enregistrement sous le nom `ms4-suivi-veterinaire` et la lecture du registre. Le port de MS4 est `8040`. Le démarrage habituel avec `dev` et les tests H2 fonctionnent avec Eureka désactivé.

Avec MySQL et un registre Eureka disponibles, se placer dans le dossier MS4. Dans le même terminal PowerShell, configurer `JAVA_HOME` pour Java 17 et renseigner `MS4_DB_USER` et `MS4_DB_PASSWORD` comme ci-dessus. Lancer ensuite MS4 avec le profil `eureka`.

```powershell
$env:EUREKA_CLIENT_SERVICEURL_DEFAULTZONE = 'http://localhost:8761/eureka/'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=eureka"
```

L'URL est facultative pour un registre local sur le port `8761`. Dans le réseau Docker du groupe, utiliser l'URL du registre partagé, par exemple `http://eureka-server:8761/eureka/`. Vérifier dans le tableau de bord Eureka que `MS4-SUIVI-VETERINAIRE` apparaît avec le statut `UP`.

## Essayer le parcours d'un dossier

MS4 vérifie l'animal avec `GET /api/animaux/{id}` avant d'ouvrir un dossier. OpenFeign transmet le JWT de l'utilisateur uniquement au client MS1.

- Profil `eureka` : Spring Cloud LoadBalancer résout `ms1-animaux` via Eureka. Démarrer MS1 et vérifier son inscription au registre.
- Sans profil : appel direct à `http://localhost:8010`. Une valeur explicite de `MS4_MS1_BASE_URL` ou `MS1_BASE_URL` remplace la découverte, même avec Eureka. Utiliser uniquement une adresse MS1 de confiance.
- Profil `dev` : simulation des animaux `1`, `2` et `12`. Utiliser `dev,eureka` pour cette simulation via la Gateway.

Un animal absent donne `404`. Une panne, une redirection, une réponse incohérente ou un dépassement du délai HTTP global de deux secondes donne `503` sans création de dossier. Resilience4j ignore les `404` et ouvre le circuit pour 15 secondes à partir de 50 % d'échecs sur les dix derniers appels comptabilisés, avec un minimum de cinq appels.

1. Dans `POST /api/vet/records`, envoyer `{"animalId":12}` en remplaçant `12` par l'identifiant d'un animal existant dans MS1. Avec `dev`, utiliser un identifiant simulé. Relever l'`id` du dossier retourné.
2. Lire le dossier avec `GET /api/vet/records/{id}` ou avec `GET /api/vet/records/by-animal/{animalId}`.
3. Dans `PATCH /api/vet/records/{id}`, envoyer `{"notesGenerales":"Suivi à planifier"}`. La valeur `null` efface les notes.

Une seconde ouverture pour le même animal renvoie `409`.

## Enregistrer une consultation

Dans `POST /api/vet/consultations`, utiliser l'`id` d'un dossier existant pour `dossierId`.

```json
{
  "dossierId": 1,
  "dateConsultation": "2026-11-25",
  "motif": "Contrôle de routine"
}
```

Les champs `diagnostic`, `poids`, `temperature` et `remarques` sont facultatifs. Si le poids est renseigné, il doit être positif.

Consulter l'historique avec `GET /api/vet/records/1/consultations`. Il est trié par date décroissante. Pour lire une consultation précise, utiliser son `id` dans `GET /api/vet/consultations/{id}`.

## Enregistrer une vaccination et consulter les rappels

Envoyer ce corps dans `POST /api/vet/vaccinations` avec l'identifiant d'un dossier existant.

```json
{
  "dossierId": 1,
  "vaccin": "Rage",
  "dateVaccination": "2026-11-25",
  "dateRappel": "2026-12-02"
}
```

L'historique est disponible dans `GET /api/vet/records/{id}/vaccinations`. Dans `PATCH /api/vet/vaccinations/{id}`, renseigner les champs à corriger. Envoyer `{"dateRappel":null}` pour retirer le rappel.

`GET /api/vet/vaccinations/reminders` retourne les vaccinations ayant une date de rappel, de la plus ancienne à la plus récente. Le filtre facultatif `beforeDate` retient les rappels strictement antérieurs à cette date. Le filtre facultatif `statut` utilise les valeurs suivantes.

- `EN_RETARD` si la date de rappel est passée.
- `A_RAPPELER` si le rappel est prévu aujourd'hui ou dans les sept prochains jours.
- `A_JOUR` si la date de rappel est plus éloignée ou absente.

La tâche quotidienne rafraîchit les statuts à 08 h 00, selon l'heure du serveur. Elle prépare un seul événement par vaccination à rappeler pour la date courante. Changer la date de rappel réinitialise `rappelPublie`. Consulter les rappels ne déclenche aucun envoi.

## Notifications internes MS7

MS4 publie sur l'exchange topic durable `refuge.events`. Chaque enveloppe JSON contient `eventId` (UUID), `eventType` (clé de routage), `occurredAt` (instant ISO) et `data`.

| Clé | Déclencheur | Champs de data |
| --- | --- | --- |
| `consultation.enregistree` | Nouvelle consultation | `animalId`, `consultationId`, `date` |
| `vaccination.rappel` | Tâche quotidienne, de J−7 à J inclus | `animalId`, `vaccin`, `dateRappel` |

La table `evenement_veterinaire` conserve les envois en attente dans la même transaction que la modification métier. Toutes les cinq secondes, MS4 tente de les publier avec le même UUID jusqu'à confirmation du routage par RabbitMQ. Le champ `rappelPublie` indique que le rappel a été mis en attente. Configurer RabbitMQ avec les variables `SPRING_RABBITMQ_HOST`, `SPRING_RABBITMQ_PORT`, `SPRING_RABBITMQ_USERNAME` et `SPRING_RABBITMQ_PASSWORD` si nécessaire.

Pour tester, créer une consultation et une vaccination avec un rappel prévu demain. Pour accélérer le contrôle en local, définir `$env:MS4_RAPPELS_CRON = '0 * * * * *'` avant de lancer MS4. Après le prochain passage, sélectionner MS7 dans Swagger, s'authentifier avec le rôle `PERSONNEL` et vérifier les deux notifications dans `GET /api/notifications/moi` (canal `INTERNE`, statut `ENVOYEE`). Aucun e-mail n'est requis.

## Suivre un traitement

Créer un traitement dans `POST /api/vet/treatments`.

```json
{
  "dossierId": 1,
  "medicament": "Médicament prescrit",
  "posologie": "Selon ordonnance",
  "dateDebut": "2026-11-25",
  "dateFin": "2026-12-05"
}
```

La date de fin est facultative. Un traitement est créé avec le statut `EN_COURS` et apparaît dans `GET /api/vet/records/{id}/treatments`. Pour le suspendre, envoyer `{"statut":"SUSPENDU"}` à `PATCH /api/vet/treatments/{id}/status`.

Les transitions suivantes sont retenues pour le développement en attendant la validation de l'équipe. Un traitement en cours peut être suspendu ou terminé. Un traitement suspendu peut reprendre ou être terminé. `TERMINE` est final. Renvoyer le statut courant retourne `200`. Une transition interdite retourne `409`.


## Test Docker autonome

Avec Docker Desktop en mode Linux, Docker Compose et Node.js 22 ou supérieur, lancer depuis le dossier MS4 :

```powershell
node docker/test-ms4.mjs
```

Le [script de test](docker/test-ms4.mjs) utilise les images de MySQL, RabbitMQ et Keycloak définies dans le fichier Compose commun. Il construit une image MS4 temporaire et lance les conteneurs sur un réseau isolé avec un realm de test. Il génère les identifiants à chaque exécution. Les ports locaux 18040, 18180 et 15674 doivent être libres.

Le test vérifie les refus d'accès anonyme et d'écriture par le personnel ordinaire, rejoue les 14 requêtes Postman avec le compte vétérinaire, contrôle les données MySQL et lit les deux événements sur une file RabbitMQ dédiée. Il appelle MS4 directement en local avec le profil `dev` qui simule MS1. Le parcours complet via Eureka, la Gateway, le realm partagé et MS7 reste à vérifier séparément.

À la fin du test, le script supprime ses propres conteneurs, volumes anonymes, réseau et image de test.

## Docker et Compose

Depuis le répertoire MS4, construire uniquement l'image avec `docker build -t local/ms4-suivi-veterinaire:1.0 .`. Le Dockerfile compile le service avec Java 17 et exécute le JAR avec un utilisateur non privilégié.

MS4 est déclaré directement dans [le fichier Compose commun](../docker-compose.yml). Il partage le serveur MySQL 8.4 de MS2 et MS3 et utilise sa propre base `veterinaire_db`, créée automatiquement si nécessaire. Le mot de passe provient de `MYSQL_PASSWORD` dans `Backend/.env`. Le réseau Docker utilise `mysql:3306` et le port publié sur le PC est `3308`. Le profil `eureka` utilise le vrai MS1.

Depuis le dossier MS4, démarrer la pile commune. Pour reprendre les anciennes données, suivre d'abord la procédure de copie ci-dessous.

```powershell
Set-Location ..
$env:MS4_PROFILES = 'eureka'
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
```

MS4 écoute sur le réseau interne au port 8040. Depuis le PC, passer par la Gateway sur 8085. Pour tester la découverte, laisser `MS4_MS1_BASE_URL` vide et vérifier dans [Eureka](http://localhost:8761/) que MS1 et MS4 sont inscrits et joignables depuis les conteneurs.

### Copie facultative des données de développement PostgreSQL vers MySQL

Depuis `Backend`, pour une ancienne installation contenant déjà des dossiers, garder PostgreSQL et son volume. Lancer les commandes dans l'ordre et arrêter à la première erreur. Ne pas démarrer MS4 entre l'arrêt et la fin de la copie.

```bash
docker compose build ms4-suivi-veterinaire
docker compose up -d --wait mysql postgres
docker compose stop ms4-suivi-veterinaire
node ms4-suivi-veterinaire/database/migrate-mysql.mjs
docker compose up -d --no-deps --no-build ms4-suivi-veterinaire
```

Le script lit PostgreSQL sans le modifier. Il refuse une destination non vide, insère les cinq tables dans une transaction MySQL et compare les nombres de lignes. Les identifiants et les événements en attente sont conservés. Vérifier un dossier via la Gateway après redémarrage. Ne pas supprimer les volumes.

### Contrôle en lecture seule via la Gateway

Depuis le dossier MS4, avec Node.js 22 ou supérieur, remplacer `12` par un identifiant existant dans MS1. Coller le jeton brut d'un vétérinaire ou d'un administrateur à l'invite PowerShell.

```powershell
$jeton = Read-Host 'Jeton Keycloak' -AsSecureString
[System.Net.NetworkCredential]::new('', $jeton).Password | node docker/check-integration.mjs 12
```

Le script vérifie Swagger, le profil actif MS8, l'animal MS1, les rappels MS4 et les notifications MS7 via `http://localhost:8085`. Il signale les droits manquants dans le jeton. Pour vérifier l'appel de MS4 vers MS1 et la livraison des événements à MS7, exécuter ensuite le parcours Postman sur des données de test.

## Parcours Postman

Importer [la collection MS4](postman/MS4.postman_collection.json). Dans un environnement Postman local, renseigner `jeton` avec le jeton d'accès brut d'un vétérinaire ou d'un administrateur. Ne pas ajouter le préfixe `Bearer` et ne pas partager la valeur. Choisir `animalId` pour un animal de test sans dossier (par défaut `12`). Exécuter les 14 requêtes dans l'ordre sur une base de test. Elles créent des données et des notifications. La collection mémorise les identifiants retournés et s'arrête sur un statut inattendu. Pour réessayer, choisir un autre animal sans dossier.

Vérifier les notifications dans MS7 avec un compte PERSONNEL. Pour tester une interruption, démarrer MS7 au moins une fois afin de créer les files, arrêter uniquement MS7 puis enregistrer une consultation. Vérifier le message en attente dans RabbitMQ, relancer MS7 et vérifier qu'une seule notification apparaît.

Les tests Maven utilisent H2, un serveur HTTP local pour MS1 et des doubles pour le décodage JWT et RabbitMQ. Ils vérifient aussi les requêtes de la collection avec MockMvc. La vérification de bout en bout via la Gateway nécessite les services du groupe.
