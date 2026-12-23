# Reponses au formulaire "Securite des donnees"

Preparees le 2026-12-23 d'apres inventaire-des-donnees.md et l'aide de Google relue ce jour-la
(https://support.google.com/googleplay/android-developer/answer/10787469). A relire avant l'envoi, session 16.

## Questions generales

| Question | Reponse |
|---|---|
| L'application collecte ou partage des donnees ? | Oui |
| Toutes chiffrees en transit ? | Oui. Aucune exception dans network_security_config.xml, un test le garde |
| Creation de compte | Oui : adresse et mot de passe, et OAuth (Google, Apple ensuite) |
| Adresse pour supprimer le compte | https://otakam.com/account/delete (redirige vers la langue du navigateur). Politique : https://otakam.com/privacy |
| Suppression de donnees sans supprimer le compte ? | Oui : une trace se supprime dans l'application ou sur le site |
| Examen de securite independant | Non |

## Donnees declarees

| Type de Google | Collectee | Partagee | Facultative | Finalites |
|---|---|---|---|---|
| Position exacte | oui (traces synchronisees ou publiees) | oui (IGN, BRouter, Photon, Valhalla) | oui | fonctionnement de l'application |
| Nom (pseudonyme) | oui | non | oui | fonctionnement, gestion du compte |
| Adresse e-mail | oui | non | oui | gestion du compte, securite |
| Identifiants utilisateur | oui | non | oui | gestion du compte, securite |
| Photos (points synchronises, captures d'un rapport) | oui | non | oui | fonctionnement |
| Autres contenus generes (noms, notes, rapports) | oui | non | oui | fonctionnement |
| Diagnostics (modele, version, parametres d'un rapport) | oui | non | oui | fonctionnement, analyse (corriger les bugs) |
| Identifiants de l'appareil (ANDROID_ID) | oui | non | NON | fonctionnement, prevention de la fraude et securite |

Aucune donnee n'est declaree ephemere.

## Pourquoi ces reponses

- Position partagee : Google dispense de declarer un envoi que l'utilisateur demande et auquel il s'attend. Deux
  envois sont automatiques et ne rentrent pas dans ce cas : une trace importee sans altitude part a l'IGN, et une trace dont
  on ouvre les statistiques part a Valhalla. D'ou "partagee".
- Publication d'une trace et rapport sur GitHub : demandes par l'utilisateur, avertissement a l'ecran. Pas un partage pour Google.
- OVH et Brevo : prestataires, pas un partage.
- Texte cherche, envoye a Photon : geste de l'utilisateur. Nous ne le recevons pas, l'historique reste sur le telephone.
- Position approximative non declaree : l'adresse IP ne sert pas a situer.
- ANDROID_ID : garde en memoire plus longtemps qu'une requete, donc pas ephemere au sens de Google.
