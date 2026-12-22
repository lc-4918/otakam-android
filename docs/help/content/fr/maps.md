# Les cartes

Changer de carte, en ajouter, les superposer et les emporter hors ligne.

## Changer de carte {#change}

Touchez le bouton des cartes, en haut à droite, ou glissez le doigt depuis le bord droit de l'écran. Touchez une carte pour l'afficher.

1. {{content_desc_relief_toggle}}.
2. {{layer_manager_maps_available}} : en ajoute à votre liste.
3. Affichage en mosaïque ou en liste.
4. Fermer.

Un appui long sur une carte permet de la déplacer dans la liste.

La carte **Otakam** est celle du départ. Elle est faite pour la randonnée et le vélo, avec les chemins, les courbes de niveau et le relief.

![Votre liste de cartes](layers)

## Ajouter des cartes à sa liste {#choose}

1. Touchez le bouton des cartes, puis le plus.
2. L'onglet {{layer_tab_online}} propose des cartes du {{layer_scope_world}} et par {{layer_scope_country}}.
3. Touchez l'image d'une carte pour l'ajouter à votre liste ou l'en retirer.

Touchez le nom d'une carte, marqué d'un petit i, pour voir ses détails.

![Les cartes du monde](layers-online)
![Les cartes par pays](layers-country)
![Les détails d'une carte](layers-details)

## Ajouter sa propre carte en ligne {#add}

1. Dans l'onglet {{layer_tab_online}}, touchez le plus.
2. Donnez un nom et l'adresse du service. Otakam accepte les adresses de tuiles avec {z}, {x} et {y}, et les styles MapLibre.
3. Ajoutez votre clé si le service en demande une.
4. Touchez {{action_check}} pour essayer, puis {{action_save}}.

![Une nouvelle carte en ligne](layers-new-online)

## Superposer deux cartes {#hybrid}

Une carte hybride pose une carte sur une autre. Par exemple, des itinéraires balisés sur une photo aérienne.

L'onglet {{layer_tab_composite}} en propose deux toutes prêtes : la carte Otakam avec les voies cyclables de l'Af3v, et la carte Otakam avec la carte {{community_map_name}}. La première est déjà dans votre liste. Touchez l'image de la seconde pour l'ajouter.

Pour créer la vôtre :

1. Ouvrez l'onglet {{layer_tab_composite}} et touchez le plus.
2. Choisissez la {{label_foreground_layer}} et son opacité.
3. Choisissez la {{label_background_layer}}.
4. Donnez un nom et touchez {{action_save}}.

![L'onglet des cartes hybrides](layers-hybrid)
![Une nouvelle carte hybride](layers-new-hybrid)

## Afficher le relief {#relief}

Touchez l'icône de montagne en haut de la liste des cartes. Des ombres font ressortir les crêtes et les vallées. Touchez-la de nouveau pour les retirer.

![La carte avec l'ombrage](map-relief)

## Télécharger une zone {#offline}

La carte téléchargée s'affiche sans réseau.

1. Affichez la carte que vous voulez emporter.
2. Touchez le bouton des cartes, le plus, puis l'onglet {{layer_tab_offline}}.
3. Touchez la flèche vers le bas.
4. Placez le cadre sur la zone voulue et touchez {{action_next}}.
5. La carte porte le nom de la commune, que vous pouvez changer. Vérifiez la taille, puis touchez {{offline_action_download}}.

{{offline_action_minimize}} laisse le téléchargement continuer pendant que vous utilisez la carte.

> Certaines cartes interdisent le téléchargement. Otakam vous le dit et vous pouvez en choisir une autre.

![Le choix de la zone](offline-area)
![Avant de télécharger](offline-config)

## Télécharger le long d'une trace {#along}

1. Dans la bibliothèque, ouvrez le menu de la trace.
2. Touchez {{action_download_map}}.
3. Choisissez la partie de la trace si vous n'avez pas besoin de tout.
4. Vérifiez la taille, puis touchez {{offline_action_download}}.

Avec la carte Otakam, tout le rectangle autour de la trace est téléchargé. Avec les autres cartes, vous choisissez aussi la largeur gardée de chaque côté.

![Télécharger le long d'une trace](offline-track)

## Place disponible {#quota}

- Sans Premium, vous pouvez garder 4 Go de cartes téléchargées au total. Avec Premium, il n'y a pas de limite au total.
- Une zone de la carte Otakam peut peser 2 Go au plus. Faites-en plusieurs si besoin.
- Une zone de la carte Otakam se lit un mois sans réseau. Elle se rouvre ensuite dès que le téléphone repasse en ligne.
- Les fichiers MBTiles que vous importez ne comptent pas.

Pour faire de la place, supprimez une carte dans l'onglet {{layer_tab_offline}}.

![Les cartes hors ligne](layers-offline)

## Importer un fichier MBTiles {#mbtiles}

Dans l'onglet {{layer_tab_offline}}, touchez la flèche vers le haut et choisissez le fichier. La carte rejoint votre liste.
