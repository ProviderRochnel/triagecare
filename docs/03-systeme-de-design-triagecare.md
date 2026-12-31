# Systeme de design TriageCare

## Identite

- Nom principal : TriageCare.
- Slogan : « La technologie au service de la santé. »
- Positionnement : SaaS hospitalier professionnel, clair et premium.
- Langue : français.
- Style : minimaliste, lumineux, dense sans surcharge.

## Palette

| Usage | Couleur |
|---|---|
| Fond général | `#F8FAFC` |
| Surface | `#FFFFFF` |
| Texte principal | `#172033` |
| Texte secondaire | `#64748B` |
| Bleu médical | `#2563EB` |
| Bleu foncé | `#172554` |
| Bleu pastel | `#E8F1FF` |
| Vert médical | `#16A34A` |
| Vert pastel | `#DCFCE7` |
| Rose pastel | `#FCE7F3` |
| Violet pastel | `#EDE9FE` |
| Bordure | `#E2E8F0` |
| Urgence | `#B3261E` |
| Avertissement | `#FFF4E0` |

## Typographie

- Police système sans dépendance externe : system UI, Segoe UI, Roboto.
- Titre principal : 1.65 à 2.35 rem selon la largeur.
- Titre de section : 1.25 rem.
- Texte courant : 0.88 à 1 rem.
- Texte secondaire : 0.72 à 0.82 rem.

## Espacements

- Base : 4 px.
- Espaces composants : 12, 16, 20, 24 px.
- Padding principal desktop : 20 à 32 px.
- Padding mobile : 12 px.
- Gap principal : 20 px.

## Rayons

- Boutons : 8 à 12 px.
- Cartes : 16 à 20 px.
- Badges : arrondi complet.
- Champs : 8 px.

## Ombres

- Ombre légère principale : `0 8px 24px rgb(15 23 42 / 5%)`.
- Éviter les ombres lourdes ou les bordures multiples.

## Navigation

### Desktop

- Sidebar fixe de 15.5 rem.
- Logo TriageCare et slogan en tête.
- Modules disponibles dans la section principale.
- Modules à venir clairement désactivés.
- Profil démo en pied de sidebar tant que l'authentification n'est pas intégrée.

### Mobile et tablette

- Sidebar masquée sous 960 px.
- Bouton menu ouvrant un Drawer PrimeNG.
- Header réduit.
- Recherche globale masquée sur très petit écran.
- Cartes empilées sous 640 px.

## Composants

- PrimeNG Card pour les regroupements.
- PrimeNG Button pour les actions.
- PrimeNG Tag pour les états.
- PrimeNG Steps pour les parcours.
- PrimeNG Select, SelectButton, Checkbox, InputText et Textarea pour les formulaires.
- PrimeNG Message pour erreurs, succès et avertissements.
- PrimeNG Panel et Fieldset pour les informations détaillées.
- PrimeNG Toolbar pour le header.
- PrimeNG Drawer pour la navigation mobile.
- PrimeIcons pour les pictogrammes.

## Accessibilite

- Cibles tactiles minimum : 44 px.
- Focus visible.
- Contraste AA sur les textes et actions.
- Labels explicites sur les champs.
- Zones live pour les alertes.
- Preferred motion réduire les animations.
- Aucun élément informatif essentiel uniquement identifiable par la couleur.

## Interdictions UI

- Ne pas afficher une statistique hospitalière sans source API.
- Ne pas présenter un module désactivé comme une fonctionnalité réelle.
- Ne pas afficher un nom, rôle ou connexion fictif comme authentifié.
- Ne jamais placer une suggestion IA avant une alerte d'urgence.
- Ne pas masquer l'avertissement médical.
