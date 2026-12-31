# J5 — Sécurité, validation humaine et audit

## Fonctionnalités livrees

### Authentification

- Page de connexion TriageCare dans Angular.
- Comptes de démonstration : administrateur, médecin, infirmier, laborantin, caissier et réceptionniste.
- Mot de passe partagé uniquement via `TRIAGECARE_DEMO_PASSWORD`.
- JWT signé via `TRIAGECARE_JWT_SECRET`.
- Durée de session : 8 heures.
- Intercepteur Angular ajoutant `Authorization: Bearer`.
- Garde de route Angular redirigeant vers `/login`.

### Autorisations gateway

- `/api/patients/**` : administrateur, médecin, infirmier, réceptionniste.
- `/api/consultations/**` : administrateur, médecin, infirmier.
- `/api/symptoms/**` : utilisateur authentifié.
- `/api/protocols/**` : administrateur, médecin, infirmier.
- `/api/audit-events/**` : administrateur.

Les routes `/internal/**` restent non exposées.

### Validation humaine

- Une consultation évaluée sans alerte peut passer en `VALIDEE`.
- Une consultation avec alerte ne peut pas être validée sur place.
- Elle passe à `REFEREE_URGENCE` uniquement après décision humaine.
- Une consultation clôturée peut passer à `REVUE`.
- Les champs de validation et de revue conservent l'acteur, la date et la note.

### Audit

- Table immuable `audit_event`, ajoutée par la migration Flyway V3.
- Actions enregistrées : création patient, création consultation, évaluation, validation,
  référencement urgent et revue.
- Endpoint administrateur : `GET /api/audit-events/consultation/{id}`.

## Garde-fous

- Aucune alerte de danger n'est masquée.
- Une alerte ne peut pas être supprimée ou modifiée après évaluation.
- Une suggestion IA reste après la décision d'alerte.
- L'identité pour les décisions est liée au compte connecté dans le front.
- Les contrôles back-end restent requis en plus des contrôles frontend.

## Comptes demo

- `admin` / mot de passe demo
- `doctor` / mot de passe demo
- `nurse` / mot de passe demo
- `lab` / mot de passe demo
- `cashier` / mot de passe demo
- `reception` / mot de passe demo

Ces comptes sont exclusivement destinés à la démonstration locale.
