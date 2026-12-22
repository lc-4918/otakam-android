# Session 6 ter : les photos des visites et du profil

Demandes de Luc du 2026-12-22, avant les captures de la session 7.

| Demande | Etat |
|---|---|
| Changer la photo de la fenetre des visites guidees | faite |
| Changer la photo de la tete de l'onglet Profil | faite |

## Travail

1. Maquette avec les onze photos de `~/Bureau/Deco_otakam` : `docs/test-photos-visites-profil.html` (non commitee).
2. Luc choisit les deux photos et leur cadrage. La page des visites de l'accueil change avec la fenetre
   (decision de Luc, 2026-12-22) : les deux gardent la meme photo, par `TourStartContent`.
3. Preparer les images (WebP, sans donnees EXIF ni position GPS), les poser dans `TourStartPage.kt` et `ProfileHeader.kt`,
   retirer celles qui ne servent plus.
4. Ajouter a `SUIVI.md` les scenes a refaire.

## Choix de Luc

- Visites guidees et accueil : `20200915_142757.jpg`, x 50, y 87, zoom 100. Image `tours_valley.webp`.
- Profil : `20210720_164822.jpg`, x 50, y 68, zoom 100, sombre 44. Image `profile_turquoise_lake.webp`, rognee en haut et
  en bas : le biais du code est rapporte a cette image.
- `onboarding_bikes.webp` et `profile_lake.webp` ne servaient plus, retirees.
