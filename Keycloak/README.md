# Keycloak - guide pour l'equipe

Regle du prof : on passe **toujours par le Gateway** (http://localhost:8085), jamais directement
sur un microservice. Meme le token se demande par le Gateway.

## 1. Installer (une seule fois)

1. Telecharger Keycloak 26.0.7 et le dezipper.
2. Le demarrer sur le port **8180** : `bin\kc.bat start-dev --http-port=8180`
3. Ouvrir http://localhost:8180 et creer le compte administrateur.
4. En haut a gauche : **Create realm** -> **Browse** -> choisir `Keycloak/realm-export.json` -> **Create**.

Si le fichier change plus tard : supprimer le realm `RefugiaKeycloack` puis le reimporter.

## 2. Les secrets (chacun les siens)

Les secrets ne sont pas dans Git. Apres l'import :

- **Clients -> gateway -> Credentials -> Regenerate** : ce secret sert dans Swagger.
- **Clients -> ms8-utilisateurs -> Credentials -> Regenerate** : le mettre dans IntelliJ, dans la
  configuration de ms8, variable `KEYCLOAK_CLIENT_SECRET`.

Ne jamais ecrire un secret dans le code ni dans un commit.

## 3. Demarrer

Keycloak, puis eureka, puis Gateway, ms8, et vos microservices.

## 4. Creer un compte et se connecter

1. Ouvrir http://localhost:8085/swagger-ui.html et choisir **MS8 Utilisateurs**.
2. `POST /api/utilisateurs/inscription` (sans etre connecte). Le compte est cree dans Keycloak et dans ms8.
3. Bouton **Authorize** : username = l'e-mail, password = le mot de passe,
   client_id = `gateway`, client_secret = celui de l'etape 2.

Chaque nouveau compte a le role `CLIENT`. Pour donner `PERSONNEL` ou `ADMIN` :
Keycloak -> **Users** -> la personne -> **Role mapping** -> **Assign role** -> *Filter by realm roles*.
Puis se reconnecter (le token garde les anciens roles).

Les utilisateurs ne sont pas dans le fichier exporte : chacun cree les siens sur son PC.

## 5. Ce que chacun ajoute dans son microservice

Modele a copier : **ms6-visites-rendezvous**.

1. `pom.xml` : `spring-boot-starter-security` et `spring-boot-starter-oauth2-resource-server`.
2. `application.properties` : les deux lignes `spring.security.oauth2.resourceserver.jwt...` de ms6.
3. Copier `common/security/SecurityConfig.java` (changer le `package` et les routes publiques).
4. Proteger les methodes : `@PreAuthorize("hasRole('PERSONNEL')")`.
5. `OpenApiConfig` : reprendre celui de ms6 pour avoir le bouton **Authorize**.
6. Si votre service en appelle un autre avec OpenFeign : copier `client/FeignTokenConfig.java`.

## 6. Le keycloakId

C'est l'identifiant de la personne connectee. Il est **different sur chaque PC** : ne jamais
l'ecrire dans le code. On le lit dans le token :

```java
@GetMapping("/mes-dons")
public List<Don> mesDons(Authentication authentication) {
    String keycloakId = authentication.getName();
    ...
}
```

Pour retrouver le profil complet : `GET /api/utilisateurs/keycloak/{keycloakId}`.

## Routes publiques (sans connexion)

`GET /api/animaux`, `GET /api/animaux/{id}`, `GET /api/visites/creneaux`, `GET /api/evenements`
et l'inscription. Tout le reste demande un token. Pour en ajouter une : `Gateway/SecurityConfig.java`.

## A savoir

- Le Gateway refuse (403) un token dont l'utilisateur n'existe pas dans ms8, ou dont le compte est
  suspendu ou desactive.
- MS7 : lire les preferences (`/api/utilisateurs/{id}/preferences`) demande maintenant un token.
- Changer l'e-mail d'un profil dans ms8 ne change pas l'e-mail de connexion dans Keycloak.
