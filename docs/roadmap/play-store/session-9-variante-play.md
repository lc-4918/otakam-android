# Session 9 : la variante Play Store

Attend : session(s) 8.

Une application du Play Store ne doit pas se mettre a jour autrement que par lui.

## Questions a Luc

- Dans la variante play, que devient la ligne de mise a jour des reglages : rien, ou un lien vers la fiche ?

## Travail

1. Deux variantes, `play` et `github`, meme `applicationId`. Le paquet `update/`, REQUEST_INSTALL_PACKAGES, les recepteurs et le reglage ne sont que dans `github`.
2. Les noms des APK et le manifeste `otakam-release.json` ne changent pas pour `github`. Suivre les chemins dans la CI, `tools/help` et la documentation.
3. Relire les ecrans premium : aucun lien vers un paiement hors du Play Store, pas de promesse d'achat impossible. L'abonnement lui-meme reste TL-33.
4. Lire la page de Google sur les paiements a la date de la session.

## Fini quand

Un test ou un controle de CI lit le manifeste fusionne de `play` et refuse REQUEST_INSTALL_PACKAGES et READ_MEDIA_IMAGES.
