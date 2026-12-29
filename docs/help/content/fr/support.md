# Sauvegarde et dépannage

Protéger vos données, mettre à jour l'application et résoudre un problème.

## Sauvegarder et restaurer {#backup}

La sauvegarde contient vos traces, vos dossiers, vos waypoints, leurs photos et vos réglages. Les cartes hors ligne n'y sont pas. Vous les téléchargerez de nouveau.

1. Ouvrez {{settings_title}}, onglet {{settings_tab_general}}, puis {{settings_section_backup}}.
2. À côté de {{settings_backup_create}}, touchez {{action_save}}.
3. Choisissez où ranger le fichier, si possible hors du téléphone.

Pour changer de téléphone, copiez ce fichier sur le nouveau, installez Otakam, puis touchez {{action_restore}}.

> Restaurer remplace tout ce que contient l'application. Restez dans Otakam jusqu'à la fin.

![La sauvegarde dans les paramètres](backup-content)

## Mettre à jour Otakam {#updates}

Quand une nouvelle version existe, Otakam le dit à l'ouverture. Touchez {{update_action_install}} et confirmez dans la fenêtre d'Android. La première fois, Android demande d'autoriser Otakam à installer des applications.

Vos traces et vos réglages sont gardés. Pour vérifier vous-même, réglez {{settings_label_updates}} sur {{update_mode_manual}} dans l'onglet {{settings_tab_general}}.

> Si une fenêtre Play Protect s'ouvre, répondez sans attendre. Sinon Android laisse l'installation en suspens.

## Libérer de la place {#space}

- Supprimez les [cartes hors ligne](maps#quota) et les [régions d'itinéraire](planner#offline) qui ne servent plus. Ce sont les plus lourdes.
- Dans {{settings_title}}, onglet {{settings_tab_general}}, {{settings_section_cache}} vide les cartes déjà vues, les points d'intérêt retenus et l'historique des lieux.

## Problèmes courants {#problems}

### La carte reste vide

Vérifiez la connexion. Sans réseau, seules les zones [téléchargées](maps#offline) ou déjà vues s'affichent. Essayez aussi une [autre carte](maps#change).

### Je ne vois pas ma position

Allumez la localisation du téléphone et autorisez Otakam à l'utiliser. La première position peut prendre une minute. Placez-vous dehors, loin des murs.

### L'enregistrement s'arrête écran éteint

Ouvrez les réglages de batterie d'Android et autorisez Otakam à fonctionner sans restriction. Certains téléphones ferment sinon les applications pour économiser l'énergie.

### Ma trace a disparu de la carte

Ouvrez la bibliothèque et vérifiez l'interrupteur de la trace et celui de son dossier. {{action_zoom_to_layer}}, dans le menu de la trace, vous y ramène.

### Le tableau de bord ne trouve pas ma trace

La trace doit être affichée et vous devez en être à moins de 30 mètres, avec la localisation allumée.

### Le profil est vide

Le fichier ne contient pas d'altitudes et Otakam n'a pas pu les chercher. Importez-le de nouveau avec une connexion Internet.

### L'itinéraire ne se calcule pas

Sans Internet, il faut avoir [téléchargé la région](planner#offline). Sinon, déplacez le départ ou l'arrivée plus près d'une route ou d'un chemin.

### Les points d'intérêt ne s'affichent pas

Zoomez davantage. Si une trace est affichée, seuls les lieux [proches d'elle](places#corridor) sont montrés.

Si un message dit que le service ne répond pas, la panne ne vient pas de votre téléphone. Ces lieux viennent de serveurs publics, parfois saturés. Attendez quelques minutes, puis déplacez un peu la carte.

### Je ne peux pas me connecter

Avec une adresse e-mail, ouvrez d'abord le lien reçu à l'inscription. Regardez dans les courriers indésirables.

## Signaler un bug ou proposer une idée {#feedback}

1. Dans {{settings_title}}, touchez le logo Otakam puis {{feedback_title}}.
2. Choisissez {{feedback_kind_bug}} ou {{feedback_kind_suggestion}}.
3. Écrivez un titre et une description. Vous pouvez ajouter jusqu'à 4 captures d'écran.
4. Touchez {{feedback_send}}.

> Le message et les captures sont publics, sur GitHub. Votre nom et votre compte n'y sont pas. Vérifiez que vos captures ne montrent pas votre adresse.

![Le formulaire](help-feedback)

## Vos données {#privacy}

- Sans compte, vos traces et vos réglages restent sur le téléphone.
- L'historique des lieux cherchés reste aussi sur le téléphone.
- Les cartes, la recherche, l'itinéraire en ligne et les points d'intérêt interrogent des services sur Internet. Ils reçoivent la zone ou le lieu demandé.
- Quand vous modifiez les étapes d'une trace, leur position est envoyée à la recherche d'adresses pour leur donner un nom, même si la recherche de lieux est éteinte.
- Avec un compte Premium, vos traces sont aussi gardées sur le serveur d'Otakam. Vous pouvez les [télécharger ou les supprimer](account#profile).

Le détail est dans la [politique de confidentialité](https://otakam.com/fr/privacy). Pour supprimer votre compte, lisez [cette page](https://otakam.com/fr/account/delete).
