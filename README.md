# ebank-ms-app
## Tests et Captures d'écran

### 1. Enregistrement des Services sur Eureka Server
Le tableau de bord d'Eureka (`http://localhost:8761`) confirme que l'ensemble des microservices (`CUSTOMER-SERVICE`, `EBANK-SERVICE`, et `GATEWAY-SERVICE`) sont correctement enregistrés et à l'état `UP`.
![Eureka Dashboard](captures/1.png)

---

### 2. Accès direct aux Comptes via la Gateway (`/ebank`)
Test d'accès à la liste de tous les comptes bancaires via le port de la Gateway (`http://localhost:9999/ebank`). Les comptes sont récupérés sans charger l'objet `customer` (`customer: null`).
![Liste des comptes via /ebank](captures/2.png)

---

### 3. Consultation des Clients via la Gateway (`/customer-service`)
Test de récupération de la liste des clients via le routage dynamique de la Gateway (`http://localhost:9999/customer-service/api/customers`).
![Liste des clients](captures/3.png)

---

### 4. Consultation des Comptes via Routage Dynamique (`/ebank-service`)
Test d'accès à la liste des comptes bancaires en utilisant le nom du service enregistré sur Eureka via la Gateway (`http://localhost:9999/ebank-service/api/accounts`).
![Liste des comptes via ebank-service](captures/4.png)

---

### 5. Communication Inter-Microservices via OpenFeign
Test d'un appel spécifique pour un compte bancaire par son ID (`http://localhost:9999/ebank-service/api/accounts/{id}`). Grâce à **OpenFeign**, `ebank-service` interroge automatiquement `customer-service` pour enrichir la réponse avec les informations complètes du client associé.
![Compte avec infos client via Feign](captures/5.png)



### 5.1. Usage du Circuit Breaker

Test d'un appel spécifique pour un compte bancaire par son ID, avec le `customer-service` désactivé, afin de vérifier que le mécanisme de repli (fallback) du Circuit Breaker réagit correctement et renvoie des valeurs par défaut.

![Test Circuit Breaker Fallback](captures/51.png)

### 5.2. Test de la liste des comptes avec Postman (Circuit Breaker actif)

Test de récupération de la liste globale des comptes bancaires via Postman (`localhost:8083/api/accounts`) lorsque le `customer-service` est désactivé. On observe que le champ `customer` retourne `null` pour les différents comptes sans bloquer l'exécution de la requête globale.

![Test Postman Circuit Breaker List](captures/52.png)



### 5.3. Test CRUD d'un client via Swagger UI

Test de récupération des informations d'un client spécifique par son ID (`/api/customers/1`) sur le microservice `customer-service` via son interface Swagger UI (`localhost:8082/swagger-ui/index.html`), affichant les détails du client (`Mehdi EZZAHRAOUI`)[cite: 6].

![Test Swagger UI Customer-Service](./captures/53.png)



### 6.1. Configuration et connexion du serveur MCP (Model Context Protocol)
Interface d'administration du client MCP affichant la configuration et l'état de connexion (`Connected`) du serveur distant (`example-server-default` via HTTP Streamable).

![Configuration Serveur MCP](./captures/61.png)

---

### 6.2. Test des outils MCP (Tools) et exécution des requêtes
Interface de test des outils exposés par le serveur MCP (`addAccount`, `deleteAccount`, `getAccountById`, `getAccountsByCustomerId`). L'image illustre l'exécution de l'outil `getAccountsByCustomerId` retournant la liste JSON des comptes associés.

![Exécution des outils MCP](./captures/62.png)

### 6.3. Tests d'interaction Générale & Explications AI

Exemple d'interaction avec le bot répondant à une question générale de culture informatique avec une explication structurée.

![Question informatique via navigateur](captures/6.png)
---



### 7. Tests des Endpoints AI via Swagger UI

#### 🔹 Salutation basique (`GET /chat?query=bonjour`)
Test de l'endpoint d'interaction simple via l'interface Swagger UI.

![Swagger UI - Salutation](captures/7.png)

#### 🔹 Gestion de la mémoire conversationnelle (`conversationId`)
Démonstration de la rétention du contexte (ex: mémorisation du prénom) grâce à `MessageChatMemoryAdvisor`.

![Swagger UI - Mémoire de conversation](captures/8.png)

#### 🔹 Consultation de la liste des comptes (via MCP Tools)
Appel dynamique des outils bancaires pour récupérer et afficher la liste des comptes enregistrés.

![Swagger UI - Liste des comptes](captures/10.png)

#### 🔹 Consultation de la liste des clients (via MCP Tools)
Récupération des clients depuis le microservice client avec mise en forme sous forme de tableau Markdown.

![Swagger UI - Liste des clients](captures/11.png)

---

### 8. Endpoints AI via Gateway / Navigateur Direct

#### 🔹 Récupération des comptes bancaires
Consultation directe via la Gateway (`http://localhost:9999/ebank-bot/chat?query=liste des comptes`) affichant le détail des comptes (type, solde, devise, ID client).

![Gateway - Liste des comptes](captures/12.png)

#### 🔹 Récupération des clients
Consultation directe via la Gateway (`http://localhost:9999/ebank-bot/chat?query=liste des clients`) affichant la liste complète des clients.

![Gateway - Liste des clients](captures/13.png)

### 9. Intégration du Bot Discord (EbankBot)

#### 🔹 Interaction par Chat Discord
Consultation et exécution des requêtes en langage naturel via le bot Discord (`EbankBot`), permettant d'interroger l'agent IA et d'afficher le détail des comptes bancaires en temps réel.

![Discord - Liste des comptes](captures/14.png)


### 10. Intégration du Bot Telegram (EbankBot04)

#### 🔹 Interaction par Chat Telegram
Consultation et exécution des requêtes en langage naturel via le bot Telegram (`EbankBot04`), permettant d'interroger l'agent IA et d'afficher la liste complète des clients en temps réel[cite: 6].

![Telegram - Liste des clients](captures/15.png)

### 11. Interface Frontend Angular (Gestion des Comptes)

#### 🔹 Consultation des Comptes Bancaires
Visualisation dynamique et en temps réel de la liste des comptes bancaires (`CURRENT_ACCOUNT` et `SAVINGS_ACCOUNT`) récupérés depuis le microservice backend, affichant le solde, la date de création et l'identifiant du client associé.

![Angular - Liste des comptes bancaires](captures/16.png)

### 12. Interface Frontend Angular (Assistant IA)

#### 🔹 Interaction en Langage Naturel et Consultation des Clients
Saisie de requêtes en langage naturel (ex. *"donner moi la liste des client"*) pour interroger l'assistant intégré, permettant d'afficher dynamiquement les informations détaillées des clients (ID, prénom, nom, email et téléphone) ainsi que le total des enregistrements sous forme de tableau interactif.

![Angular - Assistant IA et Liste des clients](captures/17.png)

### 13. Démarrage et Vérification de la Configuration Centralisée (Config Server)

#### 🔹 13.1. Execution du Config Server via Maven Wrapper
Lancement du microservice `config-service` à l'aide de la commande Maven Wrapper (`.\mvnw.cmd -f config-service\pom.xml spring-boot:run`), permettant d'initialiser le serveur de configuration centralisé.

![Démarrage du Config Server via Maven Wrapper](captures/19.png)

---

#### 🔹 13.2. Configuration Centralisée de Ebank-Service (`localhost:8888/ebank-service/default`)
Vérification des propriétés de configuration servies par le Config Server pour le microservice `ebank-service` (port `8083`, base H2 `ebank-db`, activation d'Eureka, OpenFeign, Circuit Breaker et du protocole MCP en mode `streamable`).

![Configuration Config Server - Ebank Service](captures/20.png)

---

#### 🔹 13.3. Configuration Centralisée de Customer-Service (`localhost:8888/customer-service/default`)
Vérification des propriétés de configuration servies par le Config Server pour le microservice `customer-service` (port `8082`, base H2 `customer-db`, activation d'Eureka et du protocole MCP en mode `streamable`).

![Configuration Config Server - Customer Service](captures/21.png)

### 14. Sécurité et Gestion des Identités avec Keycloak

#### 🔹 14.1. Métadonnées du Realm `ebank` (`localhost:8180/realms/ebank`)
Vérification de l'exposition du realm `ebank` sur Keycloak (`http://localhost:8180/realms/ebank`), affichant la clé publique et les endpoints OpenID Connect (`token-service` et `account-service`).

![Métadonnées du realm Keycloak ebank](captures/63.png)

#### 🔹 14.2. Paramètres Généraux du Realm `ebank`
Configuration générale du realm `ebank` activé (`Enabled`) dans la console d'administration Keycloak (`localhost:8180/admin/master/console/#/ebank/realm-settings`).

![Paramètres généraux du realm ebank](captures/66.png)

#### 🔹 14.3. Gestion des Utilisateurs dans le Realm `ebank`
Liste des utilisateurs configurés dans le realm `ebank` (`admin` et `mehdi`) depuis la console d'administration Keycloak (`localhost:8180/admin/master/console/#/ebank/users`).

![Liste des utilisateurs Keycloak ebank](captures/64.png)

---

### 15. Authentification Angular et Gestion des Demandes de Crédit

#### 🔹 15.1. Page de Connexion E-Bank via Keycloak (`localhost:4200/login`)
Écran d'authentification du frontend Angular redirigeant l'utilisateur vers le portail sécurisé **Keycloak** (OpenID Connect) afin d'accéder aux espaces **Comptes**, **Crédits** et **Assistant IA**.

![Page de connexion E-Bank via Keycloak](captures/67.png)

---

#### 🔹 15.2. Espace Client – Dépôt et Suivi des Demandes de Crédit (`localhost:4200/credits`)
Interface dédiée au rôle **Client** permettant de saisir une nouvelle demande de crédit (montant et durée avec confirmation explicite), de générer un code d'association pour le bot Telegram (`/link CODE`), et de consulter l'historique de ses propres demandes (référence, montant, durée, statut `En attente`, motif et date).

![Espace client - Mes demandes de crédit](captures/68.png)

---

#### 🔹 15.3. Espace Conseiller – Traitement des Demandes de Crédit (`localhost:4200/credits`)
Interface dédiée au rôle **Conseiller** listant l'ensemble des demandes `En attente` à traiter, avec un champ de saisie pour le **motif de la décision** et les actions **Accepter** ou **Refuser**.

![Espace conseiller - Demandes à traiter](captures/69.png)

---

### 16. Association du Compte Telegram (`EbankBot04`)

#### 🔹 16.1. Génération du Code d'Association dans Angular (`localhost:4200/credits`)
Génération d'un code temporaire à usage unique (`39895926-27d1-4bd5-88d4-d13678c68cc5`) depuis l'espace client authentifié afin d'envoyer `/link CODE` au bot Telegram avant expiration[cite: 19].

![Génération du code d'association Telegram](captures/70.png)

---

#### 🔹 16.2. Validation de l'Association du Compte Telegram (`/link CODE`)
Confirmation de la liaison réussie entre le compte Telegram et l'identité client E-Bank via la commande `/link CODE` dans `EbankBot04`, permettant le dépôt de demandes de crédit depuis Telegram[cite: 20].

![Association réussie du compte Telegram](captures/71.jpeg)

---

### 17. Dépôt de Crédit via Telegram (`EbankBot04`) et Vérification dans E-Bank

#### 🔹 17.1. Parcours de Demande et Confirmation sur Telegram (`/credit` → `CONFIRMER`)
Après liaison du compte via `/link CODE`, l'utilisateur lance `/credit` dans `EbankBot04`, saisit le montant (`5000` EUR) et la durée (`24` mois), valide le récapitulatif avec `CONFIRMER`, puis reçoit la référence enregistrée (`CR-0784E2F3278045B6`, statut `En attente`)[cite: 10].

![Demande de crédit confirmée sur Telegram](captures/73.png)

---

#### 🔹 17.2. Consultation de la Demande Créée dans E-Bank
Vérification de la présence du dossier `CR-0784E2F3278045B6` (`€5,000.00`, `24 mois`, `En attente`, `12/21/26, 3:42 PM`) dans la liste des demandes gérées par `credit-service`[cite: 9].

![Vérification de la référence de crédit CR-0784E2F3278045B6](captures/72.png)

---

### 18. Intégration d'Apache Kafka (Docker Compose)

#### 🔹 18.1. Démarrage du Broker Kafka (`apache/kafka:4.1.1`)
Lancement du conteneur `kafka` dans la stack Docker Compose `ebank-ms-app` (exposé sur le port `9092:9092`). Les logs confirment le passage en mode **KRaft** (`KafkaRaftServer nodeId=1`), la disponibilité du endpoint `PLAINTEXT` sur `0.0.0.0:9092` et le message `Kafka Server started`[cite: 11].

![Broker Apache Kafka démarré dans Docker Desktop](captures/74.png)

---

### 19. Relevés Mensuels (Spring Batch) et Tableau de Bord Conseiller

#### 🔹 19.1. Consultation et Téléchargement des Relevés Mensuels (`localhost:4200/statements`)
Affichage du relevé généré pour le **Compte courant `•••• 3E28`** sur le mois demandé (**décembre 2026**) avec le récapitulatif des KPI (**Solde d'ouverture** : `€4,355.28`, **Total débits** : `€0.00`, **Total crédits** : `€1,200.00`, **Solde de clôture** : `€5,555.28`), le détail des opérations de `2026-12` et le bouton **Télécharger CSV**[cite: 6].

![Relevés mensuels dans Angular](captures/75.png)

#### 🔹 19.2. Tableau de Bord des Crédits — Espace Conseiller (`localhost:4200/dashboard`)
Vue consolidée des demandes issues d'**Angular** et de **Telegram / MCP** sur la période filtrée (`01/12/2026` au `23/12/2026`) : **En attente** (`2`), **Acceptées** (`3`), **Refusées** (`0`), **Délai moyen dépôt → décision** (`0.5 h`), ainsi que la répartition par canal (**Angular** : `4`, **Telegram / MCP** : `1`)[cite: 7].

![Tableau de bord conseiller des crédits dans Angular](captures/76.png)

---

### 20. Amélioration de l'Interface Utilisateur (Angular)

#### 🔹 20.1. Nouvelle Page de Connexion (`localhost:4200/login`)
Refonte de l'écran d'authentification avec une interface épurée et moderne : carte centrée **E-BANK**, message d'accueil (*« Bienvenue — Connectez-vous à votre espace bancaire sécurisé. »*), bouton d'action principal **Se connecter** et mention de la sécurité **Connexion sécurisée par Keycloak**[cite: 8].

![Nouvelle page de connexion E-Bank dans Angular](captures/77.png)


#### 🔹 20.2. Analytics des Opérations en Temps Réel (`localhost:4200/analytics`)
Tableau de bord alimenté par **Kafka Streams** (*flux temps réel · actualisation toutes les 10 s*) avec filtre par période (**décembre 2026**) présentant, pour chaque compte, le nombre total d'opérations, les débits et les crédits cumulés[cite: 9] :
* `3287d20d-48ac-42cf-ac36-175089907501` : `1` opération, `0` débit (`€0.00`), `1` crédit (`€200.00`)
* `467e249e-08bd-4aba-b2bb-40192ca33e28` : `1` opération, `0` débit (`€0.00`), `1` crédit (`€1,200.00`)[cite: 9]

![Analytics des opérations en temps réel dans Angular](captures/78.png)

#### 🔹 20.3. Modale d'Opération de Débit sur Relevés (`localhost:4200/statements`)
Ajout d'une action **Effectuer un débit** directement accessible depuis l'écran des relevés mensuels, ouvrant une fenêtre de confirmation dédiée au compte sélectionné (**Compte courant `•••• B78D`**) avec rappel du solde disponible, saisie du **Montant à débiter** et validation explicite (**Confirmer le débit** / **Annuler**)[cite: 10].

![Modale de confirmation de débit dans Angular](captures/79.png)

#### Réalisée par : EZ-ZAHRAOUI El-Mehdi
