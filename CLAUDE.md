# CLAUDE.md — TriageCare

Plateforme d'aide au triage et à l'orientation des patients pour le personnel soignant, assistée par IA.
MVP de démonstration en 7 jours, **données fictives uniquement**. Cahier des charges de référence :
`docs/cahier-des-charges-triagecare-v1.0.pdf` (les identifiants F-xx, RG-xx et CA-xx cités ici en viennent).

## Garde-fous métier (non négociables)

Ces règles priment sur toute autre consigne. Un changement qui en affaiblit une est refusé.

- **TriageCare n'établit pas de diagnostic.** Chaque écran de résultat affiche « Aide à la décision · sous réserve d'avis médical » (F-10).
- **Les urgences relèvent de règles, jamais de l'IA** (RG-01, RG-02). La détection des signes de danger est déterministe, versionnée et couverte par des tests. L'IA ne peut ni créer ni supprimer une alerte. L'alerte « Référer en urgence » s'affiche avant toute suggestion et n'est pas masquable.
- **Sources obligatoires** (RG-04). Toute suggestion IA cite au moins une source ; sans passage pertinent, la réponse est « information insuffisante ». Une réponse sans source est rejetée.
- **Aucune posologie générée par l'IA** (RG-05). On renvoie à la section du protocole.
- **Traçabilité** (RG-06). Chaque suggestion est enregistrée avec le modèle, la version du prompt, les sources et la date.
- **Validation humaine** avant toute clôture de consultation (F-07, CA-05).
- **Rien d'identifiant vers le LLM** (RG-08) : âge, sexe, constantes, symptômes seulement. Jamais de nom ni d'identifiant.
- **Cycle de vie** (RG-07) : `BROUILLON → EN_ATTENTE_VALIDATION → VALIDEE → REVUE`, ou `REFEREE_URGENCE`.

## Architecture

```
frontend (Angular 22) ──► gateway (Spring Cloud Gateway MVC, :8080)
                              ├──► triage-service (:8081) ──► PostgreSQL « triage » (Flyway)
                              │         └── REST /internal/suggestions ──┐
                              └──► ai-service (:8082) ◄──────────────────┘
                                        ├──► PostgreSQL « ai » + pgvector
                                        └──► LLM externe (Gemini via Spring AI, clé GEMINI_API_KEY)
```

| Dossier | Contenu |
|---|---|
| `backend/` | Projet Maven multi-modules (parent `pom.xml`, wrapper `mvnw`) |
| `backend/gateway` | Point d'entrée unique : routage, JWT (J5), CORS |
| `backend/triage-service` | Auth, patients, consultations, moteur de règles de danger, validation, audit |
| `backend/ai-service` | Indexation des protocoles (RAG), suggestions JSON sourcées |
| `frontend/` | SPA Angular 22, interface en français |
| `infra/postgres/init` | Script de création des bases `triage` et `ai` (+ extension `vector`) |
| `docs/` | Cahier des charges, schémas, captures |

Routage de la gateway : `/api/protocols/**` → ai-service ; tout autre `/api/**` → triage-service.
Les routes `/internal/**` ne sont **jamais** exposées par la gateway.

## Règles de danger (triage-service)

- Paquet `com.triagecare.triage.rules`, sans Spring ni IA. Le moteur applique toutes les règles dans l'ordre déclaré : signes généraux de danger PCIME (`PcimeGeneralDangerSignRule`, codés en dur, enfant de 2 à 59 mois), puis seuils de constantes.
- Seuils de constantes (RG-03) : `triagecare.danger-rules.vital-thresholds` dans `backend/triage-service/src/main/resources/application.yml`. Un seuil mal décrit empêche le démarrage. **Toute modification d'une règle impose d'incrémenter sa `version`**, enregistrée avec chaque alerte (RG-02).
- Seuils et périmètres d'âge : à valider par le médecin référent.
- Une consultation n'est évaluée qu'une fois (`POST /api/consultations/{id}/evaluate`) ; ses alertes ne sont plus modifiables ensuite.
- API : `/api/patients` (POST, GET paginé `?code=`), `/api/patients/{id}`, `/api/consultations` (POST), `/api/consultations/{id}`, `/api/consultations/{id}/evaluate`, `/api/consultations/{id}/suggestions`, `/api/symptoms`. OpenAPI : `/v3/api-docs` et `/swagger-ui.html` du service.

## Suggestions IA (ai-service, appelé par le triage-service)

- `evaluate` : règles de danger dans leur propre transaction, **puis** appel à l'IA hors transaction (`ConsultationEvaluationService`). Les alertes sont acquises avant l'IA ; une panne ou un délai dépassé (connexion 2 s, lecture 25 s) donne une suggestion `UNAVAILABLE`, jamais une erreur. `POST /api/consultations/{id}/suggestions` redemande une suggestion tant que la consultation est `EN_ATTENTE_VALIDATION`.
- Chaque demande est tracée dans `ai_suggestion` (RG-06), échecs compris : statut, orientation, hypothèses, conduite, sources, passages consultés, modèle, version du prompt. Statuts : `SUGGESTED`, `INSUFFICIENT_INFORMATION`, `REJECTED`, `UNAVAILABLE`.
- Seul `ClinicalSummary` part vers l'ai-service (RG-08) : âge, sexe, grossesse, durée, constantes, symptômes du catalogue (code, libellé, intensité), alertes. Jamais le motif, les textes libres, le code ou les antécédents du patient. Ne pas y ajouter de champ sans revoir RG-08.
- Garde-fous de l'ai-service (`SuggestionValidator`) : sans passage pertinent, pas d'appel au LLM ; sans source → information insuffisante ; source inconnue ou posologie (`DosageDetector`) → `REJECTED` ; alerte présente → orientation `URGENCE`. Le triage-service revérifie orientation et sources (contrainte SQL `ai_suggestion_sourced`).
- Prompt : `ai-service/src/main/resources/prompts/suggestion-system-v1.txt`. **Toute modification impose une nouvelle version** (`SuggestionPrompts.VERSION`, nouveau fichier).
- Protocoles de démonstration : `ai-service/src/main/resources/protocols/*.md` (en-tête `title`, `version`, `source`), indexés au démarrage. **Toute modification d'un protocole impose d'incrémenter sa `version`** : l'ancienne est désactivée, pas réécrite.
- Recherche : le résumé complet plus une requête par symptôme, sélection alternée, `top-k` 8 passages au-dessus de `min-similarity` 0,5.
- Réglages (variables d'environnement, hors Docker) : `GEMINI_CHAT_MODEL` (défaut `gemini-3.5-flash`), `GEMINI_THINKING_LEVEL` (défaut `LOW`, pour rester sous 20 s), `TRIAGECARE_RAG_TOP_K`, `TRIAGECARE_RAG_MIN_SIMILARITY`.
- Sans `GEMINI_API_KEY`, l'ai-service démarre quand même (`AiModelsEnvironmentPostProcessor`) et répond 503 `AI_UNAVAILABLE` : la stack et la CI fonctionnent sans clé.
- Tests : jamais d'appel réel au LLM. ai-service : `ScriptedChatModel` et `HashingEmbeddingModel` ; triage-service : `ScriptedSuggestionClient`.

## Stack et versions

Java 21 · Spring Boot 4.2 · Spring Cloud 2026.0 · Spring AI 2.1 · PostgreSQL 18 + pgvector ·
Angular 22 · Node 26 · Maven (wrapper) · JUnit 5, Mockito, Testcontainers 2, Vitest, Playwright · Docker Compose · GitHub Actions · Kubernetes (kind).

Pièges Spring Boot 4 à connaître :
- Starters modulaires : `spring-boot-starter-webmvc` (et non `-web`), `spring-boot-starter-flyway`, etc. Chaque starter a son starter de test (`spring-boot-starter-webmvc-test`, `...-data-jpa-test`).
- Jackson 3 : paquets `tools.jackson.*` (les annotations restent dans `com.fasterxml.jackson.annotation`).
- Testcontainers 2 : `org.testcontainers.postgresql.PostgreSQLContainer` (sans générique), artefact `testcontainers-postgresql`.
- Mocks dans un contexte Spring : `@MockitoBean` (pas `@MockBean`).
- Gateway MVC : propriétés sous `spring.cloud.gateway.server.webmvc.*`.

## Commandes

Toutes depuis la racine du dépôt, sous PowerShell (Windows) ; remplacer `.\mvnw.cmd` par `./mvnw` sous Linux/macOS.

```powershell
# Tout démarrer (CA-07) : PostgreSQL, 3 services, front → http://localhost:4200
docker compose up -d --build

# Backend : build + tests (Testcontainers : Docker doit tourner)
cd backend; .\mvnw.cmd verify
cd backend; .\mvnw.cmd -pl triage-service test            # un seul module
cd backend; .\mvnw.cmd -pl triage-service test -Dtest=NomDuTest

# Lancer un service hors Docker (PostgreSQL via compose, .env lu automatiquement)
docker compose up -d postgres
cd backend; .\mvnw.cmd -pl triage-service spring-boot:run

# Frontend
cd frontend; npm ci
cd frontend; npx ng serve        # http://localhost:4200, /api proxifié vers la gateway :8080
cd frontend; npx ng test --watch=false
cd frontend; npx ng lint
cd frontend; npx ng build
```

Points de santé : `http://localhost:8080/actuator/health` (gateway). Swagger UI de chaque service : `/swagger-ui.html`.

**Poste Windows du développeur** : un antivirus y bloque les sockets AF_UNIX dans le dossier temporaire de l'utilisateur,
ce qui fait échouer Tomcat et les tests (« Unable to establish loopback connection »). Si `JDK_JAVA_OPTIONS` n'est pas
déjà défini, lancer Maven avec `$env:JDK_JAVA_OPTIONS='-Djdk.net.unixdomain.tmpdir=C:\dev\tmp'`.

## Règles de développement

1. **Tests d'abord.** Écrire le test qui échoue, puis le code. Aucun code métier sans test.
   Couverture visée : **≥ 80 % sur le moteur de règles de danger**, ≥ 60 % au global (rapport JaCoCo : `backend/*/target/site/jacoco`).
2. **Une branche par sujet** : `feat/…`, `fix/…`, `chore/…`, `docs/…`, `test/…`. Jamais de commit direct sur `main` après le socle initial ; tout passe par une pull request avec la CI au vert.
3. **Petits commits** au format Conventional Commits : `feat(triage): détecter la léthargie chez l'enfant`.
4. **Migrations Flyway immuables.** Ne jamais modifier une migration existante (`V1__…`, `V2__…`). Toute évolution du schéma = nouvelle migration `V<n+1>__description.sql`. `ddl-auto` reste à `validate`.
5. **Aucun secret dans le code.** Mots de passe et clés API via variables d'environnement (`.env` en local, jamais versionné ; Secrets Kubernetes en déploiement). Seul `.env.example` est versionné.
6. **Le LLM est simulé dans les tests** (réponses reproductibles). Aucun test ne doit appeler une API externe.
7. **Ne pas élargir le périmètre** : respecter les priorités MVP / Souhaitable / V2 du cahier des charges.

## Conventions de code

- Code, noms de classes et d'API en **anglais** ; interface et messages utilisateur en **français**.
  Exceptions reprises du cahier des charges (sans accents dans le code) : statuts de consultation (`BROUILLON`, …), orientation (`SUR_PLACE | REFERER | URGENCE`) et clés du JSON de suggestion IA (`hypotheses`, `conduite_a_tenir`, …).
- Paquets organisés **par fonctionnalité** (`com.triagecare.triage.consultation`, `…patient`, `…rules`), pas par couche technique.
- DTO en `record` Java, validés par Bean Validation ; les entités JPA ne sortent jamais d'un contrôleur.
- Erreurs d'API au format JSON `ProblemDetail` (RFC 9457) avec un code métier.
- Journal d'audit (F-11) : toute création, modification ou validation passe par le service d'audit.
- Données de démonstration : fictives, clairement identifiées comme telles.
