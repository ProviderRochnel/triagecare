# Plan de refonte UI/UX TriageCare

## Objectif

Adapter TriageCare a une direction SaaS hospitaliere moderne, claire et premium, sans modifier les routes et
fonctionnalites backend existantes. La refonte sera progressive et validee par tranche.

## Principes directeurs

- Fond general blanc casse, #F8FAFC.
- Sidebar compacte et stable.
- Header discret avec recherche, date, notifications et profil.
- Cartes arrondies avec ombres legeres.
- Couleurs pastel reserves aux differences d'information.
- Rouge reserve aux alertes critiques et urgences.
- Vert reserve aux confirmations et etats positifs.
- Typographie lisible, densite confortable, acces mobile.
- PrimeNG comme base de composants.
- Aucun graphique ou chiffre historique sans source API reelle.

## Systeme de design

### Fichiers prevus

- Variables CSS globales pour couleurs, rayon, ombres, espacements et typographie.
- Composants structurels : logo, header, sidebar, page shell, breadcrumbs et cartes KPI.
- Composants d'etat : chargement, erreur, vide, confirmation et toast.
- Composants metier : patient, consultation, alerte, suggestion et source.

### Composants PrimeNG a utiliser

- Toolbar pour le header.
- Drawer ou Layout Sidebar pour la navigation mobile.
- Menu et PanelMenu pour la navigation.
- Card pour les sections et KPIs.
- Steps pour le parcours patient.
- Button, InputText, Textarea, Select, SelectButton et Checkbox pour les formulaires.
- Message, Toast, Tag et Badge pour les etats.
- Table, Paginator et Filter pour les listes.
- Dialog pour les confirmations.
- Fieldset et Panel pour les groupes d'information.
- Chart uniquement lorsque des API historiques ou des sources reelles sont disponibles.

### Modele responsive

- Desktop : sidebar fixe, contenu principal large.
- Tablette : sidebar repliable, grilles a deux colonnes.
- Mobile : navigation Drawer, cartes empilees, actions principales accessibles.
- Cibles tactiles >= 44 px.
- Aucune table depassant horizontalement sans gestion scroll/resume mobile.

## Etape 1 — Shell applicatif

1. Ajouter une route dashboard placeholder uniquement avec des donnees reelles disponibles.
2. Conserver la route `/` comme route publique de travail jusqu'a l'introduction de l'authentification.
3. Remplacer l'enveloppe actuelle par un layout :
   - sidebar TriageCare ;
   - slogan « La technologie au service de la santé » ;
   - header ;
   - zone de contenu.
4. Ajouter les entrées de navigation prevues sans masquer les modules non implementes :
   - Parcourir, Patients, Consultations ;
   - entrer les futurs modules seulement lorsqu'une API ou fonctionnalite existe.
5. Ajouter recherche globale uniquement sur les entites disponibles.

## Etape 2 — Systeme de design

1. Centraliser les tokens visuels dans `styles.scss`.
2. Supprimer les styles dupliques du parcours.
3. Harmoniser PrimeNG avec la palette hospitaliere.
4. Definir les variantes de cartes, badges, boutons, champs et messages.
5. Ajouter des styles focus, contraste, densite et reduced-motion.

## Etape 3 — Dashboard prioritaire

Le dashboard affichera uniquement des donnees existantes ou clairement marquees comme « donnees non disponibles »
jusqu'a ce que les APIs soient creees.

KPI candidats realisables :

- nombre de fiches patients existantes ;
- nombre de consultations existantes ;
- nombre d'urgences deterministes ;
- nombre de consultations en attente de validation ;
- nombre de suggestions indisponibles ou insuffisantes.

Les metriques rendez-vous, hospitalisations, lits, recettes, laboratoire, stocks ou personnel ne seront pas affichées
avec des valeurs fictives.

Le dashboard utilisera une API ou des endpoints statistiques backend approuves. Aucun calcul UI ne peut inventer
d'information clinique.

## Etape 4 — Parcours patient et consultation

1. Conserver les fonctions actuelles de recherche, creation, saisie et evaluation.
2. Presenter le parcours en trois etapes PrimeNG.
3. Rendre les cartes de patient et les formulaires responsives.
4. Classer les symptomes en fieldsets explicites.
5. Afficher l'alerte d'urgence comme premier bloc de resultat.
6. Garder la suggestion IA apres l'alerte.
7. Afficher les sources, le modele, la version du prompt et l'etat de suggestion.
8. Ajouter chargement, erreur, retry et validation sans modifier les regles de cycle de vie.

## Etape 5 — Pages de reference

Adaptation progressive uniquement selon les modules disponibles :

- Patients : tableau pagine, recherche, creation, fiche.
- Consultations : tableau, filtre de statut, detail et evaluation.
- Protocoles : liste et provenance, selon l'API existante.
- Futurs modules : rendez-vous, hospitalisations, laboratoire, pharmacie, caisse.

## Etape 6 — Roles et permissions

Cette etape depend d'une implemenation backend. Ne pas creer de role-side-only dans Angular.

Le backend devra fournir :

- utilisateurs ;
- roles ;
- JWT ;
- gardes de route ;
- permissions ;
- identification de l'etablissement ;
- redirection selon le role.

Le frontend pourra ensuite adapter le menu, les actions et les sections visibles.

## Etape 7 — Responsive, accessibilite et verification

- Tests Angular unitaires et d'interaction.
- Playwright pour les parcours critiques.
- Verification desktop, tablette et mobile.
- Verification clavier, focus et noms accessibles.
- Contraste AA.
- Respect des messages d'urgence.
- Aucun texte de donnee fictive sans etiquette.
- Aucun appel LLM reel dans les tests.

## Ordre d'implementation recommande

1. Systeme de design et shell responsive.
2. Navigation TriageCare avec routes reelles.
3. Tableau de bord a partir des APIs disponibles.
4. Refonte patients et consultations.
5. Etats UX communs.
6. Authentification, JWT et roles.
7. Adaptation des modules futurs apres backend.

## Etat d'avancement

### Partie deja livree

- Shell TriageCare avec sidebar fixe desktop.
- Navigation Drawer responsive pour tablette et mobile.
- Header avec date, recherche globale visuelle, notifications, connexion et profil demo.
- Logo TriageCare et slogan officiel.
- Dashboard d'accueil avec identité TriageCare.
- Cartes des modules disponibles : Patients, Consultations et Suggestions IA.
- Liste explicite des modules à venir sans statistiques fictives.
- Routes `/` pour le dashboard et `/triage` pour le parcours clinique.
- Design tokens globaux pour fond, couleurs, ligne, rayon et ombre.
- PrimeIcons ajouté pour les pictogrammes.

### Partie non livree

- Données utilisateur et profil réel.
- JWT et rôles.
- Statistiques historiques backend.
- Graphiques consultables.
- Rendez-vous, hospitalisations, laboratoire, pharmacie et caisse.
- Tableaux métier complets pour les entités actuellement disponibles.

## Decisions a valider avant implementation

- Faut-il utiliser un nom d'etablissement personnalise ou TriageCare comme marque principale ?
- Le dashboard doit-il etre reserve aux comptes administratifs lorsqu'ils seront disponibles ?
- Quel endpoint utilise pour les compteurs et historiques reels ?
- PrimeNG 21 doit-il rester en version de compatibilite ou passer Angular 22 vers PrimeNG 22 avec licence valide ?
- Faut-il conserver la version demo sans JWT, ou integrer J5 avant la suite graphique ?
