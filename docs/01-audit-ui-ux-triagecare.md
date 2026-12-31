# Audit UI/UX TriageCare

## Etat date

Audit realise avant toute modification de la refonte UI.

## Synthese

TriageCare est un MVP Angular 22 / Spring Boot compose de trois services backend, d'une gateway et de PostgreSQL.
L'application actuelle prend en charge les patients, les consultations, les alertes de danger deterministes et les
suggestions IA sourcées. Elle ne contient pas encore l'ensemble d'un systeme hospitalier complet.

## Architecture technique

### Frontend

- Angular 22 en composants standalone.
- PrimeNG 21 avec le theme PrimeOne/Aura via `@primeuix/themes`.
- PrimeNG necessite actuellement `legacy-peer-deps` car sa declaration de peers vise Angular 21 alors que le projet
  utilise Angular 22.
- Reactive Forms.
- HttpClient via l'API relative `/api`.
- Une seule route Angular : `/`.
- Tests Vitest integres au builder Angular.
- Interface responsive avec CSS, sans composant de graphique installe.

### Backend

- Gateway Spring Cloud Gateway MVC sur le port 8080.
- `triage-service` sur le port 8081 : patients, consultations, symptomes, regles de danger et suggestions.
- `ai-service` sur le port 8082 : protocoles RAG, indexation pgvector et suggestions IA.
- PostgreSQL 18 avec deux bases : `triage` et `ai`.
- Docker Compose pour l'execution locale.
- Flyway pour les migrations.

### Routage

- `/api/protocols/**` vers `ai-service`.
- Les autres `/api/**` vers `triage-service`.
- `/internal/**` reste volontairement non expose par la gateway.

## Fonctionnalites presentes

### Patients

- Creation d'une fiche avec age, sexe, grossesse optionnelle et donnees cliniques autorisees.
- Recherche paginee par code patient.
- Consultation d'une fiche par identifiant.

### Consultations

- Creation d'un brouillon.
- Saisie du motif, de la duree d'evolution, des constantes et des symptomes.
- Catalogue structure de symptomes.
- Evaluation deterministe des alertes de danger.
- Demande ou redemande de suggestion IA.
- Affichage prioritaire de l'alerte d'urgence.
- Avertissement medical permanent.

### IA

- Recherche RAG dans les protocoles.
- Reponse structurée, sources obligatoires et garde-fous.
- Rejet des posologies generees.
- Mode indisponible sans cle Gemini.

## APIs disponibles

- `POST /api/patients`
- `GET /api/patients/{id}`
- `GET /api/patients?code=&page=&size=`
- `POST /api/consultations`
- `GET /api/consultations/{id}`
- `POST /api/consultations/{id}/evaluate`
- `POST /api/consultations/{id}/suggestions`
- `GET /api/symptoms`
- `GET/POST /api/protocols/**`

## Pages et composants existants

- Barre d'application PrimeNG.
- Avertissement medical permanent.
- Parcours patient en trois etapes.
- Carte de recherche ou creation patient.
- Formulaire de consultation.
- Panneaux d'alertes, suggestions et sources.
- Service Angular `TriageApi`.

## Authentification et droits

L'authentification JWT annoncee dans la feuille de route n'est pas encore implemente dans le frontend ni dans les
services observes. Aucun role, garde de route, profil utilisateur, permission ou page de connexion n'existe actuellement.

Par consequence, les vues Administrateur, Medecin, Infirmier, Laborantin, Caissier et Receptionniste ne peuvent pas
encore etre controlees par des permissions reelles. Elles seront ajoutees uniquement avec un mecanisme backend
autorise, sans simuler l'autorisation dans le seul frontend.

## Modules non implémentés

Les informations suivantes sont absentes des API, entites et routes actuelles :

- rendez-vous ;
- hospitalisations ;
- lits et chambres ;
- dossiers medicaux complets ;
- laboratoire et analyses ;
- pharmacie et stocks ;
- facturation et caisse ;
- personnel medical ;
- rapports statistiques ;
- notifications persistantes ;
- historique d'activites ;
- tableau de bord avec valeurs historiques.

Ces modules ne seront pas representes comme operationnels tant qu'ils ne disposent pas de donnees et d'API reelles.

## Incoherences UI actuelles

- L'interface est construite autour d'une seule page de triage.
- Les styles restants mixent CSS natif et classes PrimeNG.
- La navigation ne dispose pas encore de sidebar, header de page ou menu profil.
- Certaines pages ou composants n'ont pas d'etat de chargement, vide ou erreur unifies.
- L'identite de l'application doit etre centralisee dans un systeme de design.
- La marque affiche actuellement « TriageCare » sans logo institutionnel ni slogan.

## Garde-fous non negotiables

- TriageCare n'etablit pas de diagnostic.
- Les signes de danger restent deterministes et prioritaires.
- Toute suggestion IA doit citer au moins une source.
- L'IA ne genere aucune posologie.
- Aucun identifiant personnel n'est transmis au LLM.
- La validation humaine reste requise avant cloture.
- Le disclaimer permanent doit rester visible.
