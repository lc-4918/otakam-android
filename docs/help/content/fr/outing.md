# Pendant la sortie

Se situer, suivre une trace, être prévenu si on la quitte et enregistrer son passage.

## Voir sa position {#position}

Allumez la localisation du téléphone. Votre position apparaît sur la carte. La flèche indique la direction.

Le bouton de centrage garde votre position au milieu de l'écran :

- Allumé, la carte vous suit. Si vous la déplacez, elle revient sur vous au bout de quelques secondes. Un appui la ramène tout de suite.
- Quand la carte est déjà centrée, un appui éteint le centrage. Vous pouvez alors regarder ailleurs sans que la carte bouge.

Vous pouvez changer le symbole, sa couleur et sa taille dans {{settings_title}}, onglet {{settings_tab_map}}.

![La position sur la carte](outing-position)

## Le tableau de bord {#dashboard}

Touchez le bouton {{content_desc_dashboard}}. S'il n'est pas sur la carte, allumez-le dans {{settings_title}}, onglet {{settings_tab_map}}.

Il montre la vitesse, la distance, la durée et le dénivelé de la sortie. Glissez-le vers le haut ou vers le bas pour en voir plus ou moins. {{dash_reset}} remet les compteurs à zéro.

Les statistiques affichées sont personnalisables : choisissez celles que vous voulez voir et la taille de chacune. Ouvrez {{settings_title}}, onglet {{settings_tab_map}}, et touchez la flèche à côté de [{{settings_sw_track_follow}}](settings#dashboard-fields).

![Le tableau de bord](outing-dashboard)

## Suivre une trace {#follow}

Touchez {{action_follow_track}} : dans la bibliothèque, c'est dans le menu d'une trace. Après un calcul, c'est dans le [panneau de l'itinéraire](planner#follow). Le tableau de bord s'ouvre sur la trace, et le suivi commence dès que vous en êtes à moins de 30 mètres.

![Une trace suivie](outing-follow)

Vous pouvez aussi ouvrir le tableau de bord vous-même. Il reconnaît la trace affichée sur laquelle vous vous trouvez, et l'alerte reste éteinte tant que vous ne touchez pas la cloche.

Une fois la trace suivie, le tableau de bord ajoute son nom, la distance, le dénivelé et le temps restants, et votre place sur le profil. Le temps restant est calculé avec votre vitesse moyenne. Otakam reconnaît aussi le sens dans lequel vous avancez.

> Otakam ne donne pas d'instructions vocales. La trace, votre position et l'alerte vous guident.

## L'alerte d'éloignement {#alert}

Elle vous prévient quand vous vous écartez de la trace suivie, même écran éteint.

- La cloche du tableau de bord l'allume ou l'éteint.
- Un message rouge donne la distance qui vous sépare de la trace. L'alerte s'arrête quand vous revenez.
- La distance de déclenchement est de 50 mètres. Elle se règle de 20 à 500 mètres.
- Le son et la vibration sont éteints au départ. Allumez-les si votre téléphone reste dans la poche.

Ces réglages sont dans {{settings_title}}, onglet {{settings_tab_map}}, sous {{settings_section_off_track}}. Pour que l'alerte allume aussi l'écran, Android demande une autorisation. Otakam vous propose de l'ouvrir quand vous allumez le son.

![L'alerte d'éloignement](outing-alert)

## Enregistrer une trace {#record}

1. Au départ, touchez le rond rouge.
2. La trace se dessine en rouge. L'enregistrement continue écran éteint et une notification le rappelle.
3. Pour un arrêt, touchez le même bouton puis {{recording_action_pause_short}}. Touchez {{recording_action_resume_short}} pour repartir.
4. À l'arrivée, touchez {{recording_action_finish}}.
5. Gardez le nom proposé ou tapez le vôtre. {{recording_finish_details}} permet de choisir la discipline et le dossier.
6. Touchez {{action_save}}. La trace rejoint la bibliothèque.

{{action_continue}} revient à la carte sans arrêter la sortie. La corbeille supprime la trace pour de bon.

![Pause ou fin](recording-bubble)
![Donner un nom](recording-finish)

## Économiser la batterie {#battery}

- Éteignez l'écran : l'enregistrement, le suivi et l'alerte continuent.
- N'allumez {{settings_sw_keep_screen_on}} que si vous regardez souvent la carte.
- [Téléchargez la carte](maps#offline) avant de partir et passez en mode avion. La localisation marche sans réseau.

> Si l'enregistrement s'arrête écran éteint, ouvrez les réglages de batterie d'Android et autorisez Otakam à fonctionner sans restriction.
