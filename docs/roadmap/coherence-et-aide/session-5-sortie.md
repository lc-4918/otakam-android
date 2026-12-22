# Session 5 : la sortie

Points : bug 6, incoherences 15 et 22.

## Travail

1. Compteur : ecarter un saut de position impossible. Le plafond de vitesse depend de l'usage, tenir compte d'une
   descente a velo et d'une reprise apres une perte du signal. Verifier si l'enregistrement a le meme defaut.
2. Notifications dans la langue de l'application : `LocalePrefs.wrap` pose aussi sur les services.
3. Fin d'enregistrement : proposer tout de suite "Parcours_AAAAMMJJ", puis le nom des communes s'il arrive avant que
   l'utilisateur ait touche au champ (`location/RecordingSession.kt`, `ui/recording/RecordingFinish.kt`).

## Questions a Luc

- Nom provisoire : "Parcours" suit-il la liste de mots de la session 1, et se traduit-il ?

## Aide et captures probables

Chapitre `outing.md`. Scene `recording`. Seule la fin d'enregistrement change a l'ecran.
