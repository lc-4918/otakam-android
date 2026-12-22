# Maps

Change the map, add others, put one over another and take them offline.

## Changing the map {#change}

Tap the maps button at the top right, or swipe from the right edge of the screen. Tap a map to show it.

1. {{content_desc_relief_toggle}}.
2. {{layer_manager_maps_available}}: adds maps to your list.
3. Tiles or list.
4. Close.

Press and hold a map to move it in the list.

**Otakam** is the map you start with. It is made for hiking and cycling, with paths, contour lines and relief.

![Your list of maps](layers)

## Adding maps to your list {#choose}

1. Tap the maps button, then the plus.
2. The {{layer_tab_online}} tab offers maps by {{layer_scope_world}} and by {{layer_scope_country}}.
3. Tap the picture of a map to add it to your list or remove it.

Tap the name of a map, marked with a small i, to see its details.

![Maps of the world](layers-online)
![Maps by country](layers-country)
![The details of a map](layers-details)

## Adding your own online map {#add}

1. In the {{layer_tab_online}} tab, tap the plus.
2. Give a name and the address of the service. Otakam accepts tile addresses with {z}, {x} and {y}, and MapLibre styles.
3. Add your key if the service needs one.
4. Tap {{action_check}} to try it, then {{action_save}}.

![A new online map](layers-new-online)

## Putting one map over another {#hybrid}

A hybrid map places one map over another. For example, marked trails over an aerial photo.

The {{layer_tab_composite}} tab has two ready-made ones: the Otakam map with the Af3v cycle routes, and the Otakam map with the {{community_map_name}} map. The first one is already in your list. Tap the picture of the second one to add it.

To create your own:

1. Open the {{layer_tab_composite}} tab and tap the plus.
2. Choose the {{label_foreground_layer}} and its opacity.
3. Choose the {{label_background_layer}}.
4. Give a name and tap {{action_save}}.

![The hybrid maps tab](layers-hybrid)
![A new hybrid map](layers-new-hybrid)

## Showing the relief {#relief}

Tap the mountain icon at the top of the list of maps. Shading brings out the ridges and the valleys. Tap it again to remove it.

![The map with shading](map-relief)

## Downloading an area {#offline}

A downloaded map works without a network.

1. Show the map you want to take with you.
2. Tap the maps button, the plus, then the {{layer_tab_offline}} tab.
3. Tap the downward arrow.
4. Place the frame over the area you want and tap {{action_next}}.
5. The map takes the name of the town, which you can change. Check the size, then tap {{offline_action_download}}.

{{offline_action_minimize}} lets the download go on while you use the map.

> Some maps do not allow downloading. Otakam tells you so and you can choose another one.

![Choosing the area](offline-area)
![Before downloading](offline-config)

## Downloading along a track {#along}

1. In the library, open the menu of the track.
2. Tap {{action_download_map}}.
3. Choose the part of the track if you do not need all of it.
4. Check the size, then tap {{offline_action_download}}.

With the Otakam map, the whole rectangle around the track is downloaded. With the other maps, you also choose the width kept on each side.

![Downloading along a track](offline-track)

## Available space {#quota}

- Without Premium, you can keep 4 GB of downloaded maps in total. With Premium, there is no limit on the total.
- One area of the Otakam map can be 2 GB at most. Make several if you need to.
- An area of the Otakam map can be read for a month without a network. After that, it opens again as soon as the phone is back online.
- MBTiles files you import do not count.

To free up space, delete a map in the {{layer_tab_offline}} tab.

![Offline maps](layers-offline)

## Importing an MBTiles file {#mbtiles}

In the {{layer_tab_offline}} tab, tap the upward arrow and choose the file. The map joins your list.
