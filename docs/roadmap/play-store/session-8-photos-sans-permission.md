# Session 8 : les photos sans READ_MEDIA_IMAGES

Google reserve cet acces aux applications centrees sur les photos. Otakam s'en sert pour retrouver les photos citees par un GPX importe (`ui/routes/ImportFlow.kt`).

## Questions a Luc

- Sur maquette : choisir un dossier de photos, choisir les photos une a une, ou les deux ?

## Travail

1. Remplacer la lecture directe par le selecteur du systeme (dossier ou photos), sans permission, et apparier par nom de fichier.
2. Retirer READ_MEDIA_IMAGES et READ_MEDIA_VISUAL_USER_SELECTED du manifeste. Etudier READ_EXTERNAL_STORAGE (Android 12 et avant).
3. Import sans photos toujours possible. Textes en huit langues, aide.

## Fini quand

Un GPX avec photos s'importe sans demande de permission, essai sur appareil avec l'accord de Luc.
