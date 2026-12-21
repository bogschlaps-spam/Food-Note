# Food Note

Catalogue alimentaire personnel : fiches d'aliments, prix par quantité, points de vente, carte, roulette, budget.

## Compiler avec GitHub

1. Envoie le contenu du projet dans un dépôt GitHub (ou remplace `FoodNote.zip` et lance le workflow « Extraire le projet »).
2. Onglet **Actions → Build APK → Run workflow**.
3. Télécharge l'artefact **FoodNote-debug-apk** et installe l'APK.

## Version 1.0.0

- **Catalogue** : fiches (nom, catégorie, description, photo, date d'ajout), favoris, recherche sans accents, filtres (catégorie, prix max, distance, favoris), tri, filtres enregistrables.
- **Prix** : plusieurs points de vente par aliment, prix selon la quantité (1 plat, 2 plats, 3 plats…), mention « Moins cher », historique daté avec courbe.
- **Carte** (OpenStreetMap, gratuite) : repères par catégorie, recherche d'adresse, appui long pour ajouter un point de vente, fiche du point de vente, ma position.
- **Choisir** : roulette (avec filtres), budget (ce que tu peux acheter + combinaisons plat + boisson), près de moi.
- Données locales conservées après fermeture ; mise à jour depuis la v0.1 sans perte de fiches.

## Services externes

- Tuiles de carte : OpenStreetMap (gratuit, nécessite Internet ; les zones déjà vues sont gardées en cache).
- Recherche d'adresse : Nominatim (gratuit, usage modéré, déclenchée par le bouton de recherche du clavier).
- Position : service de localisation d'Android, aucune clé.

## Structure

- `data/` : base Room (v2), dépôt, calculs (`CatalogIndex`), position, recherche d'adresse
- `ui/list`, `ui/detail`, `ui/offer`, `ui/map`, `ui/choose`, `ui/components`
- Textes dans `res/values/strings.xml` (prêt pour d'autres langues)
