# Backup and troubleshooting

Protect your data, update the app and solve a problem.

## Backing up and restoring {#backup}

The backup contains your tracks, folders, waypoints, their photos and your settings. Offline maps are not in it. You will download them again.

1. Open {{settings_title}}, {{settings_tab_general}} tab, then {{settings_section_backup}}.
2. Next to {{settings_backup_create}}, tap {{action_save}}.
3. Choose where to put the file, if possible somewhere other than the phone.

To change phones, copy this file to the new one, install Otakam, then tap {{action_restore}}.

> Restoring replaces everything in the app. Stay in Otakam until it is finished.

![The backup in the settings](backup-content)

## Updating Otakam {#updates}

When there is a new version, Otakam tells you when you open it. Tap {{update_action_install}} and confirm in the Android window. The first time, Android asks you to allow Otakam to install apps.

Your tracks and settings are kept. To check yourself, set {{settings_label_updates}} to {{update_mode_manual}} in the {{settings_tab_general}} tab.

> If a Play Protect window opens, answer it right away. Otherwise Android leaves the installation waiting.

## Freeing up space {#space}

- Delete the [offline maps](maps#quota) and the [route regions](planner#offline) you no longer use. They take up the most space.
- In {{settings_title}}, {{settings_tab_general}} tab, {{settings_section_cache}} clears the maps already seen, the points of interest kept and the history of places.

## Common problems {#problems}

### The map stays empty

Check the connection. Without a network, only areas you have [downloaded](maps#offline) or already seen are shown. Also try [another map](maps#change).

### I cannot see my position

Turn on location on the phone and allow Otakam to use it. The first position can take a minute. Stand outside, away from walls.

### Recording stops when the screen is off

Open the battery settings of Android and allow Otakam to run without restrictions. Otherwise some phones close apps to save power.

### My track has disappeared from the map

Open the library and check the switch of the track and the one of its folder. {{action_zoom_to_layer}}, in the menu of the track, takes you back to it.

### The dashboard does not find my track

The track must be shown and you must be within 30 meters of it, with location on.

### The profile is empty

The file contains no elevations and Otakam could not look them up. Import it again with an Internet connection.

### The route is not worked out

Without the Internet, you need to have [downloaded the region](planner#offline). Otherwise, move the start or the destination closer to a road or a path.

### Points of interest do not appear

Zoom in further. If a track is shown, only places [near it](places#corridor) are displayed.

If a message says the service is not responding, your phone is not at fault. These places come from public servers, which are sometimes overloaded. Wait a few minutes, then move the map a little.

### I cannot sign in

With an email address, first open the link you received when you signed up. Look in your spam folder.

## Reporting a bug or suggesting an idea {#feedback}

1. In {{settings_title}}, tap the Otakam logo and then {{feedback_title}}.
2. Choose {{feedback_kind_bug}} or {{feedback_kind_suggestion}}.
3. Write a title and a description. You can add up to 4 screenshots.
4. Tap {{feedback_send}}.

> The message and the screenshots are public, on GitHub. Your name and your account are not in them. Check that your screenshots do not show your address.

![The form](help-feedback)

## Your data {#privacy}

- Without an account, your tracks and settings stay on the phone.
- The history of places you searched for also stays on the phone.
- Maps, search, online route planning and points of interest use services on the Internet. They receive the area or the place requested.
- When you edit the stops of a track, their position is sent to the address search to give them a name, even if place search is off.
- With a Premium account, your tracks are also kept on the Otakam server. You can [download or delete them](account#profile).

Details are in the [privacy policy](https://otakam.com/en/privacy). To delete your account, read [this page](https://otakam.com/en/account/delete).
