# La fiche, champ par champ

Preparee le 2026-12-23 (session 13). Ce que la Play Console demande et quoi y mettre. Regles relues ce jour-la :

- https://support.google.com/googleplay/android-developer/answer/9866151 (images)
- https://support.google.com/googleplay/android-developer/answer/9859152 (creation, longueurs des textes)
- https://support.google.com/googleplay/android-developer/answer/9898842 (titre, icone, description : ce qui est interdit)
- https://support.google.com/googleplay/android-developer/answer/9859673 (categorie et tags)
- https://support.google.com/googleplay/android-developer/answer/9859455 et 15748846 (contenu de l'application, acces des examinateurs)
- https://support.google.com/googleplay/android-developer/answer/9867159 (public vise)
- https://support.google.com/googleplay/android-developer/answer/9876937 (contenu publie par les utilisateurs)
- https://support.google.com/googleplay/android-developer/answer/14738291 (applications de sante)

## Creer l'application

| Champ | Reponse |
|---|---|
| Nom | Otakam: GPS Maps and Tracks |
| Langue par defaut | anglais (Etats-Unis), en-US : vue par tout pays sans traduction |
| Type | Application |
| Prix | Gratuite. Une application gratuite ne peut plus devenir payante, les achats integres restent possibles |
| Courriel de contact | contact@otakam.com |

## Fiche principale

Cinq langues (Luc) : en-US, fr-FR, es-ES, de-DE, it-IT. Les textes a coller sont dans `textes/<langue>/`, les images dans `images/`.

| Champ | Fichier | Limite |
|---|---|---|
| Nom de l'application | title.txt | 30 caracteres |
| Description courte | short-description.txt | 80 |
| Description complete | full-description.txt | 4 000 |
| Icone | images/icon.png, la meme partout | 512 x 512 |
| Banniere | images/<langue>/feature.png | 1024 x 500 |
| Captures de telephone | images/<langue>/screenshot-1.jpg a 7 | 2 a 8, ici 1080 x 1920 |
| Textes alternatifs | champ `alt` de textes/<langue>/images.json | 140, limite prise par prudence |
| Captures de tablette | aucune | facultatives, voir les restes |
| Video | aucune | facultative |

Slogan (Luc) : "Cartes et traces GPS, hors ligne". Ordre des captures (Luc) : profil, suivi, itineraire, relief, bibliotheque,
enregistrement, carte hors ligne.

Refaire les images apres un changement de texte ou de capture : `tools/play-store/store_listing.py`. Avec `--check`, il controle
seulement. Les ecrans viennent des captures de l'aide.

Droits : la seule carte montree est celle d'Otakam, avec ses mentions au bas de chaque image. Ni logo Google, ni vue satellite, ni
carte d'un tiers. Traces d'exemple de l'aide.

## Parametres de la fiche

| Champ | Reponse |
|---|---|
| Categorie | Cartes et navigation. Google y range "Navigation tools, GPS, mapping" |
| Tags | cinq au plus, a choisir dans la liste de la console : navigation, cartes, randonnee, velo, activites de plein air, ou les plus proches |
| Courriel | contact@otakam.com |
| Site | https://otakam.com |
| Telephone | celui de l'entreprise, session 15 |

## Pays

Europe (Luc). A cocher dans "Pays et regions" de la version de production :

Allemagne, Autriche, Belgique, Bulgarie, Chypre, Croatie, Danemark, Espagne, Estonie, Finlande, France, Grece, Hongrie, Irlande,
Italie, Lettonie, Lituanie, Luxembourg, Malte, Pays-Bas, Pologne, Portugal, Republique tcheque, Roumanie, Slovaquie, Slovenie,
Suede. Hors Union : Albanie, Bosnie-Herzegovine, Islande, Liechtenstein, Macedoine du Nord, Moldavie, Monaco, Norvege, Royaume-Uni,
Saint-Marin, Serbie, Suisse, Ukraine, Vatican.

Google n'a pas forcement tous ces noms : les petits Etats et l'outre-mer francais suivent parfois un autre pays. Andorre, Montenegro et
Kosovo sont a chercher aussi.

Russie et Bielorussie : a cocher aussi, sauf si c'est illegal (Luc, 2026-12-24). Google y accepte les applications gratuites et leurs mises a
jour, mais y a suspendu les paiements : pas de Premium vendu la-bas. Aucune interdiction europeenne trouvee pour une application de
randonnee gratuite, sans avis juridique. Relire les regles de Google et de l'Union a la session 16, avant de cocher.

## Contenu de l'application

| Page | Reponse |
|---|---|
| Regles de confidentialite | https://otakam.com/privacy |
| Annonces | Non. L'application ne presente que son propre Premium, sans banniere ni ecran intercale |
| Acces a l'application | Une partie est restreinte, voir plus bas |
| Classification du contenu | voir plus bas |
| Public vise | 16-17 ans et 18 ans et plus (accord de Luc, 2026-12-24). Moins de 13 ans exclu : sinon, regles des applications pour enfants |
| Securite des donnees | [securite-des-donnees.md](securite-des-donnees.md) |
| Services au premier plan, plein ecran, position precise | [declarations.md](declarations.md) |
| Applications de sante | "Activity and Fitness" : l'application enregistre une sortie a pied ou a velo. Google ne cite pas la randonnee, c'est la lecture la plus prudente |
| Identifiant publicitaire | Non utilise |
| Actualites, administration publique, finance | Non |

## Classification du contenu

La page d'aide de Google ne publie pas les questions : elles sont a lire a l'ecran. Reponses prevues :

- Categorie : utilitaire ou autre, pas un jeu ni un reseau social.
- Violence, sexe, langage grossier, drogue, jeux d'argent : non.
- Les utilisateurs echangent-ils ou publient-ils du contenu ? OUI : une trace publiee est visible des autres, avec son nom et le pseudonyme.
- Position actuelle partagee avec d'autres utilisateurs ? NON : une trace publiee est une sortie passee, choisie une a une.
- Achats de biens numeriques ? NON tant que Premium ne se vend pas dans l'application. A refaire avec TL-33.

## Acces des examinateurs

Compte a creer par Luc avec un vrai courriel du domaine, PREMIUM sans date de fin. Le mot de passe ne va que dans la console et dans le
gestionnaire de mots de passe de Luc, jamais dans ce depot.

1. Creer l'adresse play-review@otakam.com (ou un alias vers admin@otakam.com), puis le compte sur otakam.com, et confirmer le courriel.
2. Administration du site, onglet des comptes : accorder Premium sans date.
3. Y mettre deux ou trois traces d'exemple, sans donnees de Luc.
4. Se connecter avec ce compte dans la variante play avant chaque envoi. Un examinateur peut l'avoir supprime en essayant la suppression.

Google demande des acces valables a tout moment, de partout, sans code a usage unique. Texte a coller :

> Everything except the Premium features works without an account.
>
> To sign in: open the menu (top left button), tap the person icon at the bottom, then enter the email address and the password below.
> There is no one-time code and no two-step verification.
>
> This account has Premium access. It opens points of interest (settings, Map tab), track synchronization with otakam.com
> (settings, Profile tab), track publishing (menu of a track) and offline maps with no total limit. Premium is not sold in the app.
>
> Please do not publish a track or delete the account during the review: published tracks are visible to real users.
> Account deletion is in settings, Profile tab.
