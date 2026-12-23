# Les clés du Play Store

Deux clés, deux rôles :

| Clé | Rôle | Si elle est perdue ou volée |
|---|---|---|
| **Clé de l'application** | Signe ce que les téléphones installent. C'est celle des APK de GitHub depuis le début. | Irremplaçable hors du Play Store. À sauvegarder à part. |
| **Clé d'envoi** | Signe seulement l'App Bundle remis à Google, qui le re-signe avec la clé de l'application. | Se remplace depuis la Play Console. |

Remettre à Google la clé actuelle, au lieu de le laisser en créer une, est ce qui permet à la version du Play Store de
s'installer par-dessus celle de GitHub en gardant les données. C'est aussi ce qui garde valables les liens
`https://otakam.com` et la connexion Google, liés à son empreinte.

Aucune clé, aucun mot de passe et aucun fichier produit par PEPK n'entre dans le dépôt.

## 1. Créer la clé d'envoi (sans compte Google)

À faire une seule fois, dans un vrai terminal, avec `gh` connecté :

```bash
tools/play-store/create_upload_key.sh
```

Le script crée `~/otakam-cles/otakam-upload.jks` (RSA 4096, plus de 27 ans) et son certificat public
`otakam-upload-certificate.pem`. Il propose ensuite de poser les deux secrets de la CI, `PLAY_UPLOAD_KEYSTORE` et
`PLAY_UPLOAD_PASSWORD`. Copier le dossier sur un autre support, et le mot de passe dans un gestionnaire.

## 2. Vérifier la clé de l'application (sans compte Google)

Les secrets GitHub ne se relisent pas : le fichier `.jks` d'origine et son mot de passe doivent exister ailleurs, sinon la
remise à Google est impossible.

```bash
keytool -list -v -keystore /chemin/vers/la-cle-actuelle.jks
```

L'empreinte SHA-256 doit être celle des APK publiés :

```
65:99:6D:B3:3C:BD:3B:CD:F7:F6:3E:5A:17:C8:E2:99:53:38:D1:02:81:EA:11:F5:A7:F5:24:68:6B:4B:1C:AB
```

Contrôlé le 2026-12-23 sur l'APK de la v0.57.2 : RSA 4096, valable jusqu'au 15 novembre 2053. Google demande RSA 2048 au
moins et une validité au-delà du 22 octobre 2033.

## 3. Remettre la clé de l'application à Google (compte Play ouvert)

À la première version, **avant** tout passage en test ouvert ou en production : ce choix ne se change plus ensuite.

1. Play Console, préparation de la première version, section "Signature d'application" (App signing), changer la clé de
   signature, puis l'option Java Keystore.
2. Télécharger depuis cette page PEPK (`pepk.jar`) et la clé publique de chiffrement.
3. Hors du dépôt, lancer la commande affichée par la page. Elle a cette forme, et demande les mots de passe :

   ```bash
   java -jar pepk.jar --keystore=/chemin/vers/la-cle-actuelle.jks --alias=ALIAS --output=otakam-cle-chiffree.zip \
       --include-cert --rsa-aes-encryption --encryption-key-path=encryption_public_key.pem
   ```

   Si la page en montre une autre, c'est la sienne qui compte.
4. Envoyer `otakam-cle-chiffree.zip`, puis donner `otakam-upload-certificate.pem` comme certificat de la clé d'envoi.
5. Contrôler dans la page que l'empreinte de la clé de signature est celle ci-dessus, et celle de la clé d'envoi une autre.
6. Effacer le zip. Garder la clé de l'application : Google ne la rend pas.

Répété le 2026-12-23 avec des clés jetables : le zip contient la clé chiffrée et le certificat.

## 4. Envoyer une version

Au tag `vX.Y.Z`, le job **Build signed Play Store bundle** produit l'artefact `otakam-play-vX.Y.Z`, gardé 14 jours :

```bash
gh run download ID_DE_L_EXECUTION -n otakam-play-vX.Y.Z
```

## 5. Essayer l'App Bundle

`bundletool` fabrique depuis l'App Bundle les APK qu'un téléphone recevrait :

```bash
java -jar bundletool.jar build-apks --bundle=otakam-play-vX.Y.Z.aab --output=otakam.apks \
    --ks=/chemin/vers/la-cle-actuelle.jks --ks-key-alias=ALIAS
java -jar bundletool.jar install-apks --apks=otakam.apks
```

Signer avec la clé de l'**application**, comme le fera Google. Avec une autre, Android refuse l'installation par-dessus la
version en place, et désinstaller celle-ci effacerait ses données.

## 6. Clé d'envoi perdue

Créer une nouvelle clé avec le script, dans un autre dossier, puis Play Console, page de signature, "Demander la
réinitialisation de la clé d'envoi", avec le nouveau certificat. La clé de l'application ne change pas, les téléphones ne
voient rien.
