# Declarations des services et du plein ecran

Preparees le 2026-12-23 (session 12) pour la variante play. Console Play, page "Contenu de l'application". Textes en anglais, a
coller tels quels. Regles relues ce jour-la :

- https://support.google.com/googleplay/android-developer/answer/13392821 (services, plein ecran)
- https://support.google.com/googleplay/android-developer/answer/9888379 (criteres d'un service au premier plan)
- https://support.google.com/googleplay/android-developer/answer/10144311 (explication avant l'autorisation)
- https://developer.android.com/develop/background-work/services/fgs/timeout (six heures de dataSync)

Google demande une declaration et une video par TYPE de service. Le plein ecran a une declaration, sans video demandee.
L'envoi a la montre n'est pas dans la variante play (Luc, 2026-12-23) : rien a declarer pour lui.

## 1. FOREGROUND_SERVICE_LOCATION

Cas a cocher : "Background Location Updates: Navigation".

Description :

> Otakam is a hiking and cycling map. The service runs only while the user is following a track or recording their outing, both
> started by a tap in the app. It draws the recorded track, measures progress along the followed track, and alerts the user when
> they move away from it, with the phone in a pocket and the screen off. A permanent notification shows that it is running and has a
> button to stop it. When nothing is being followed or recorded, location is read only while the app is on screen.
> The app does not request ACCESS_BACKGROUND_LOCATION.

Effet d'une interruption ou d'un report :

> The recorded track would have missing sections that cannot be recovered, and the user would no longer be warned after a wrong
> turn, which is when the alert matters.

Video : video 1. Lien : https://www.youtube.com/watch?v=7o6O2QW1Q7g

## 2. FOREGROUND_SERVICE_DATA_SYNC

Cas a cocher : "Network transfer: Upload or download".

Description :

> The user chooses an area in the settings and taps it to download its offline routing data, so that routes can be calculated
> without a network. An area can weigh several hundred megabytes. The service keeps this download running when the user leaves the app
> or turns the screen off. A notification shows the progress and has a button to stop it. The service ends with the download. A
> download that was interrupted resumes when the app is opened again.

Effet d'une interruption ou d'un report :

> The user usually downloads an area just before leaving for a place without coverage. If the system defers or stops the transfer,
> the data is missing once they are offline and no route can be calculated.

Video : video 2. Lien : https://www.youtube.com/watch?v=ZQDi2mF8zhU

## 3. USE_FULL_SCREEN_INTENT

L'application est-elle une application d'appel ou de reveil ? NON. L'autorisation n'est donc pas donnee d'office.

Usage :

> When the user follows a track with the off-track alert on, the phone is usually in a pocket with the screen off. If they move away
> from the track, the full-screen intent turns the screen on and shows the map. The app asks for this permission when the user turns
> on the alert sound, and explains why. If it is refused, the alert still rings and appears as a normal notification. It is never used
> for ads or promotion.

Refusee : le son, la vibration et la notification prioritaire restent (LocationService.postOffTrackAlert). Seul l'ecran reste noir.
Verifie dans le code, pas encore sur un Android 14.

## 4. ACCESS_FINE_LOCATION (nouvelle, obligatoire le 2027-01-27)

Annoncee le 2026-04-15, lue le 2026-12-23 : https://support.google.com/googleplay/android-developer/answer/17033915. Elle vaut pour
toute application qui demande la position precise, quel que soit son targetSdk. Le formulaire doit s'ouvrir en decembre 2026 : ses
questions exactes sont a lire dans la console.

Cas a cocher : navigation et suivi en direct ("Navigation", "Live tracking").

Pourquoi la position approximative ou le bouton de position ne suffisent pas :

> Otakam follows a hiking or cycling track and records the outing. Both need continuous, precise positions for the whole outing: the
> app draws the recorded track, measures progress along the followed track and warns the user when they are a few dozen meters away
> from it. An approximate position is off by kilometers and cannot tell one trail from another. A one-time location button gives a
> single position, not a track. Location is read only after the user turns it on, and never without a visible notification when the app
> is not on screen.

Le bouton de position devient obligatoire pour les usages ponctuels seulement quand l'application visera Android 17 (targetSdk 37).
Google retire aussi la surveillance de zone (geofencing) des usages permis d'un service, le meme jour. La navigation reste admise. Ne
jamais appeler "geofence" l'alerte d'eloignement : elle compare la position a la trace suivie, elle ne surveille pas une zone.

## Tournage

Tournees le 2026-12-24 sur le S10e, avec une position simulee, en ligne sur la chaine Otakam, non repertoriees. L'ecran eteint n'est pas
montre, le telephone se verrouille : une autre application est ouverte a la place. Le plan ci-dessous reste valable pour les refaire.

Une seule video par lien, moins d'une minute, application en anglais, sans montage qui cache un geste. Ni parcours personnel, ni
adresse, ni notification d'une autre application : mode Ne pas deranger, heure et icones coupees au montage, trace d'exemple livree avec
l'application (EV1 Nantes Hendaye). La position reelle de Luc apparait sur la carte : tourner loin de chez lui, ou avec une position
simulee.

Video 1, suivi et enregistrement :

1. Ouvrir la carte sans autorisation : la boite "How your location is used", toucher Continue, accorder dans la fenetre d'Android.
2. Toucher le bouton rouge : l'enregistrement demarre.
3. Suivre la trace d'exemple depuis la bibliotheque.
4. Ouvrir le volet : la notification du suivi et son bouton d'arret.
5. Eteindre l'ecran quelques secondes, le rallumer : la trace a continue.
6. Terminer l'enregistrement et arreter le suivi : la notification disparait.

Video 2, telechargement :

1. Reglages, donnees d'itineraire hors ligne, ajouter une zone, toucher la zone.
2. Revenir a l'accueil du telephone, ouvrir le volet : la notification et la progression.
3. Toucher le bouton d'arret : la notification disparait, puis montrer dans l'application que le telechargement est arrete.

Hebergement : YouTube, non repertorie (Luc). Luc envoie les videos sur sa chaine, puis les liens se remplissent ci-dessus. Le nom et
la photo de la chaine se voient, choisir une chaine Otakam plutot que personnelle.
