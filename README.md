# TriageCare

Plateforme d'aide au triage et à l'orientation des patients pour le personnel soignant, assistée par IA.

> **TriageCare n'établit pas de diagnostic.** C'est un outil d'aide à la décision destiné à des professionnels de santé ;
> la décision finale appartient toujours au soignant et au médecin. Projet de démonstration : **données fictives uniquement**.

![CI](../../actions/workflows/ci.yml/badge.svg)

## Stack

Java 21 · Spring Boot 4.2 · Spring Cloud Gateway · Spring AI · PostgreSQL 18 + pgvector · Angular 22 ·
Docker Compose · GitHub Actions · Kubernetes

## Architecture

```
Angular (SPA) ──► gateway :8080 ──┬──► triage-service :8081 ──► PostgreSQL « triage »
                                  │        │ REST interne
                                  └──► ai-service :8082 ◄──┘ ──► PostgreSQL « ai » (pgvector)
                                                          └──► LLM (Gemini)
```

- **gateway** : point d'entrée unique, routage, sécurité JWT, CORS.
- **triage-service** : patients, consultations, moteur de règles de danger (déterministe), validation, revue, audit.
- **ai-service** : indexation des protocoles (RAG) et suggestions structurées, toujours sourcées, sans posologie.

## Démarrage rapide

Prérequis : Docker Desktop.

```bash
docker compose up -d --build
```

Puis ouvrir http://localhost:4200. Santé de l'API : http://localhost:8080/actuator/health.
Arrêt : `docker compose down` (ajouter `-v` pour effacer la base).

Les mots de passe par défaut ne servent qu'au développement local. Pour les changer, ou ajouter la clé du LLM,
copier `.env.example` en `.env`. Sans clé Gemini, l'application fonctionne (alertes de danger comprises) mais
les suggestions IA s'affichent comme « IA indisponible ».

## Développement

Prérequis : JDK 21, Node 26, Docker Desktop.

| Action | Commande |
|---|---|
| Tests back-end (Testcontainers) | `cd backend && ./mvnw verify` |
| Lancer un service hors Docker | `docker compose up -d postgres` puis `cd backend && ./mvnw -pl triage-service spring-boot:run` |
| Front en mode développement | `cd frontend && npm ci && npm start` (API proxifiée vers :8080) |
| Tests / lint front | `cd frontend && npm run test:ci && npm run lint` |

Sous Windows, utiliser `mvnw.cmd` à la place de `./mvnw`.
Les règles de développement (tests d'abord, branches, migrations, secrets) sont décrites dans [CLAUDE.md](CLAUDE.md).

## Structure

```
backend/     Maven multi-modules : gateway, triage-service, ai-service
frontend/    Application Angular
infra/       Initialisation PostgreSQL (puis manifestes Kubernetes)
docs/        Cahier des charges
```

## Avancement

- [x] J1 : monorepo, Docker Compose, squelettes Spring Boot et Angular, CI
- [x] J2 : triage-service (patients, consultations, règles de danger)
- [x] J3 : ai-service (RAG, suggestions sourcées) et appel depuis le triage-service
- [ ] J4 : parcours soignant dans le front (premier flux disponible : patient, évaluation et résultat ; parcours à compléter)
- [ ] J5 : sécurité JWT, validation, revue médicale, audit
- [ ] J6 : tableau de bord, tests Playwright, Kubernetes, démo en ligne
- [ ] J7 : documentation, captures, comptes de démonstration

## Dépannage

**Windows : « Unable to establish loopback connection » au démarrage d'un service ou des tests.**
Certains antivirus bloquent les sockets locaux (AF_UNIX) que Java crée dans le dossier temporaire de l'utilisateur.
Indiquer un autre dossier à Java :

```powershell
[Environment]::SetEnvironmentVariable('JDK_JAVA_OPTIONS', '-Djdk.net.unixdomain.tmpdir=C:\dev\tmp', 'User')
```
