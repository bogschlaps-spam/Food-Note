# Food Note

Catalogue alimentaire personnel : fiches d'aliments (photo, catégorie, description), puis prix, points de vente et carte (étapes suivantes).

## Compiler avec GitHub

1. Crée un dépôt GitHub vide, puis envoie-y tout le contenu de ce dossier (y compris le dossier caché `.github`).
2. Va dans l'onglet **Actions** du dépôt : le workflow **Build APK** se lance à chaque envoi (ou clique sur *Run workflow*).
3. Quand il est terminé (coche verte), ouvre l'exécution et télécharge l'artefact **FoodNote-debug-apk** (un zip qui contient `app-debug.apk`).
4. Décompresse-le sur ton téléphone et installe l'APK (autorise l'installation depuis cette source si Android le demande).

En cas d'échec (croix rouge), ouvre l'étape en erreur dans Actions et envoie-moi le message.

## Étape 1 (cette version)

- Catalogue : ajouter, modifier, supprimer une fiche (nom obligatoire, tout le reste facultatif).
- Photo depuis la galerie ou l'appareil photo, réduite et stockée dans l'appli.
- Recherche sans accents et filtre par catégorie.
- Données conservées après fermeture (base locale Room).
- Le schéma de base contient déjà les tables points de vente et prix, utilisées à l'étape 2.

## Structure

- `data/` : base Room, dépôt, stockage des images
- `model/` : catégories
- `ui/` : écrans (liste, détail, formulaire), navigation, thème
- Textes dans `res/values/strings.xml` (prêt pour d'autres langues plus tard)
