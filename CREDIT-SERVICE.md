# Crédit et authentification Keycloak

Le service crédit conserve ses demandes dans sa propre base H2 et est exposé par la Gateway à `/credit-service`. Keycloak authentifie les utilisateurs; aucun `JWT_SECRET` ni `IDENTITY_PROVISIONING_KEY` n'est requis. Le module `auth-service` a été supprimé.

## Démarrer Keycloak en développement

Avec Docker Desktop, ouvrez PowerShell et lancez Keycloak en mode développement. Remplacez le mot de passe admin par une valeur forte :

```powershell
$env:KC_BOOTSTRAP_ADMIN_USERNAME = "admin"
$env:KC_BOOTSTRAP_ADMIN_PASSWORD = "Remplacez-par-un-secret-admin-fort"
docker run --name ebank-keycloak -p 8180:8080 `
  -e KC_BOOTSTRAP_ADMIN_USERNAME `
  -e KC_BOOTSTRAP_ADMIN_PASSWORD `
  quay.io/keycloak/keycloak:latest start-dev
```

Cette configuration est destinée au développement local, pas à la production. Ouvrez `http://localhost:8180`, puis connectez-vous à la console d'administration avec les identifiants ci-dessus. Ce compte admin sert à gérer Keycloak; ce n'est pas un compte conseiller E-Bank.

## Configurer le realm, le client et les rôles

1. Dans la console d'administration, créez un realm nommé `ebank` et sélectionnez-le.
2. Dans **Realm roles**, créez les rôles `CLIENT` et `ADVISOR`.
3. Dans **Clients**, créez un client OpenID Connect nommé `ebank-angular`. Désactivez **Client authentication**, activez **Standard flow**, et laissez **Direct access grants** désactivé. Ajoutez `http://localhost:4200/*` aux **Valid redirect URIs** et `http://localhost:4200` aux **Web origins**. Aucun secret client ne doit être ajouté dans Angular.
4. Dans **Client scopes**, ouvrez le scope dédié `ebank-angular-dedicated`, ajoutez un mapper de type **User Attribute**, puis configurez-le ainsi : **User attribute** `customerId`, **Token claim name** `customerId`, **Claim JSON type** `String`, et activez **Add to access token**. L'application utilise ce claim pour rattacher une demande à l'identifiant vérifié du client. Ne donnez pas cet attribut aux conseillers.
5. Pour chaque client bancaire existant, créez un utilisateur dans **Users** avec un nom d'utilisateur. Dans **Attributes**, ajoutez `customerId` avec l'identifiant numérique exact de ce client dans `customer-service`. Dans **Credentials**, définissez un mot de passe, puis dans **Role mapping**, attribuez le rôle realm `CLIENT`.
6. Créez les comptes des conseillers de la même façon, mais attribuez `ADVISOR` et ne renseignez pas `customerId`.

Les clients doivent d'abord exister dans `customer-service`. Chaque compte Keycloak est une identité de connexion distincte; créer un utilisateur Keycloak ne crée pas un client bancaire. Les rôles applicatifs utilisés actuellement sont `CLIENT` et `ADVISOR`; aucun rôle `ADMIN` E-Bank n'est implémenté.

Si un client peut se connecter mais ne peut pas déposer de demande et voit une erreur indiquant que `customerId` manque, vérifiez l'attribut **customerId** de son utilisateur et le mapper du client `ebank-angular`. Déconnectez ensuite complètement l'utilisateur puis reconnectez-le pour obtenir un nouveau jeton. L'interface ne demande jamais au client de saisir cet identifiant et l'API ne fait pas confiance à une valeur envoyée dans le formulaire.

Pour les relevés, `ebank-service` accepte aussi un claim `customerId` textuel lorsqu'il est associé explicitement à un identifiant client bancaire dans sa configuration (`app.customer.identity-mappings.<valeur-du-claim>=<id-numérique>`). Le profil local mappe actuellement `mehdi` vers le client bancaire `1`. Ajoutez une entrée de configuration par identité client si le claim envoyé par Keycloak est un nom plutôt qu'un ID numérique ; les demandes de crédit conservent leur identifiant client tel qu'il apparaît dans le jeton.

La page **Comptes** et les API `/ebank-service/api/accounts/**` sont réservées au rôle `ADVISOR`. Un client ne voit pas le lien dans Angular et l'API refuse également son jeton s'il tente d'appeler directement cette route.

Dans l'Assistant IA Angular, un client peut demander un crédit en langage naturel, préciser le montant et la durée, puis confirmer le récapitulatif. L'enregistrement utilise le jeton Keycloak du client connecté : il n'a pas à fournir son nom ou son identifiant. Le dépôt Telegram et sa confirmation MCP restent indépendants.

## Configurer l'application et la lancer

La configuration publique Angular se trouve dans `angular-front/public/keycloak.json` :

```json
{
  "url": "http://localhost:8180",
  "realm": "ebank",
  "clientId": "ebank-angular"
}
```

Adaptez cette URL si Keycloak n'est pas accessible depuis le navigateur à `localhost:8180`. Le service crédit valide les jetons contre l'issuer `http://localhost:8180/realms/ebank`; remplacez la variable `KEYCLOAK_ISSUER_URI` si l'URL joignable depuis le service est différente. L'issuer doit correspondre exactement au claim `iss` des jetons.

Démarrez Config Server, Eureka, `customer-service`, Gateway et `credit-service`, puis Angular. La connexion est gérée par Keycloak. Pour le dépôt Telegram, configurez encore `TELEGRAM_CREDIT_BOT_KEY` avec la même valeur dans `credit-service` et `ebank-bot`; cette clé interne reste distincte du token Telegram.

## Vérifier

Ouvrez `http://localhost:4200/login`, connectez-vous via Keycloak et soumettez une demande depuis l'espace crédits. Vérifiez qu'elle apparaît ensuite dans la liste du même client. Un conseiller connecté avec le rôle `ADVISOR` voit la file des demandes et peut enregistrer une décision avec motif.

API exposées via Gateway :

- `POST /credit-service/api/credit-applications` — client authentifié avec rôle `CLIENT` et claim `customerId`.
- `GET /credit-service/api/credit-applications/mine` — demandes du client authentifié.
- `GET /credit-service/api/credit-applications/pending` — file conseiller (`ADVISOR`).
- `POST /credit-service/api/credit-applications/{reference}/decision` — décision conseiller, motif obligatoire; une décision ne peut pas être remplacée.
- `POST /credit-service/api/telegram/link-codes` — crée un code d'association Telegram pour le client.

Renvoyer un code au même compte Telegram déjà associé au même client est sans effet et ne crée pas de doublon. Le bot attend la confirmation explicite `CONFIRMER` avant d'utiliser l'outil MCP. Une conversation interrompue avant cette confirmation ne crée aucune demande.
