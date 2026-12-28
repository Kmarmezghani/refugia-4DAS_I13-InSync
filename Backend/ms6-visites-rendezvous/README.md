# MS6 · Visites et rendez-vous

Microservice de Refugia (équipe InSync, 4DAS_I13). Responsable : Kmar.

Il gère les **créneaux** de visite, les **visites** réservées par le public, les **événements**
(journées d'adoption, ateliers) avec leurs **inscriptions** et leur **liste d'attente**.

| | |
|---|---|
| Port | 8060 |
| Nom Eureka | `ms6-visites` |
| Base | PostgreSQL `visite_db` (tables `creneau`, `visite`, `evenement`, `inscription`) |
| Appelle | MS1 (OpenFeign : l'animal doit exister et être DISPONIBLE) |
| Publie | `visite.creee`, `visite.annulee`, `evenement.annule`, `liste-attente.promue` |
| Écoute | `animal.statut.modifie` (file `ms6.animal.statut`) |
| Sécurité | Resource server Keycloak (JWT, rôles dans `realm_access.roles`) |

## Routes (par la Gateway, port 8085)

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/visites/creneaux`, `/api/visites/creneaux/{id}` | liste publique ; détail : connecté |
| POST, PUT, DELETE | `/api/visites/creneaux`, `/lot`, `/{id}` | PERSONNEL |
| POST | `/api/visites` | CLIENT pour soi, PERSONNEL pour autrui |
| GET | `/api/visites?visiteurId=` | PERSONNEL ou propriétaire |
| DELETE | `/api/visites/{id}` | propriétaire (24 h avant au plus tard) ou PERSONNEL |
| PATCH | `/api/visites/{id}/effectuee` | PERSONNEL |
| GET | `/api/evenements?aVenir=true` | public |
| POST | `/api/evenements` | PERSONNEL |
| PATCH | `/api/evenements/{id}/annuler` | **ADMIN seulement** |
| GET | `/api/evenements/mes-inscriptions` | connecté |
| POST, GET, DELETE | `/api/evenements/{id}/inscriptions[/{inscriptionId}]` | s'inscrire : CLIENT pour soi ; lister : PERSONNEL ; se désinscrire : propriétaire ou PERSONNEL |

Dans Keycloak, ADMIN est un rôle composite qui contient PERSONNEL : un administrateur a aussi tous les droits du personnel.
Codes d'erreur : 400 données invalides, 401 sans jeton, 403 droit insuffisant, 404 introuvable,
409 règle métier (créneau complet, animal non disponible, moins de 24 h, **places modifiées en même temps**),
503 MS1 indisponible.

## Règles à retenir

- Un créneau ne peut pas en chevaucher un autre (409).
- Changer l'horaire d'un créneau ou le supprimer annule ses visites confirmées (événement `visite.annulee`).
- Un animal qui n'est plus DISPONIBLE : ses visites à venir sont annulées (événement `animal.statut.modifie`).
- Événement complet : le participant entre en liste d'attente ; une désinscription promeut le premier.
- **Dernière place** : les créneaux et les événements ont un numéro de version (verrou optimiste).
  Si deux demandes prennent la dernière place en même temps, la seconde reçoit 409 et peut réessayer.
- Appel à MS1 : délai 2 s, 3 essais, coupe-circuit (Resilience4j) ; MS1 arrêté → 503, rien n'est enregistré.

## Lancer

Avec Docker (recommandé), depuis `Backend/` :

```
docker compose up -d --build ms6-visites
```

En local (IntelliJ ou Maven), avec PostgreSQL et RabbitMQ de Docker (`docker compose up -d postgres rabbitmq`) :

```
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/visite_db
set DB_PASSWORD=postgres
.\mvnw.cmd spring-boot:run
```

Documentation : `http://localhost:8060/swagger-ui.html` ; santé : `http://localhost:8060/actuator/health`.

## Tests

```
.\mvnw.cmd test
```

Base H2 en mémoire, sans Eureka, RabbitMQ ni Keycloak (jeton simulé). Couvre : règles métier des créneaux, visites
et inscriptions, résilience vers MS1 (retry, coupe-circuit), sécurité des routes (401, 403, 200), annulation
d'un événement réservée à l'ADMIN, conflit de version sur la dernière place.

## Outils

- `postman/MS6.postman_collection.json` : une requête par route. Aucun secret dans le fichier : renseigner
  `gatewaySecret`, `username` et `password` dans les variables Postman.
- `database/donnees-test.sql` : créneaux et événements d'exemple.
