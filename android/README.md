# L'application Android

Une WebView sur l'application web de ce dépôt, servie depuis le téléphone lui-même.

## Construire

```bash
# 1. l'application web (une fois, et après chaque changement dans client/)
cd ../client && npm install && npm run build     # -> client/dist

# 2. l'APK
cd ../android
ANDROID_SDK=/chemin/vers/sdk ./build.sh          # -> build/muqriwarsh-1.0.0.apk
```

Ce que `build.sh` attend du SDK :

- `build-tools` (testé avec 36.0.0) : `aapt2`, `d8`, `zipalign`, `apksigner` — par défaut `$SDK/bt/android-16`,
  à changer avec `BUILD_TOOLS=…` ;
- une plateforme (testée avec l'API 36) : `android.jar` — par défaut `$SDK/plat/android-36/android.jar`,
  à changer avec `ANDROID_JAR=…` ;
- un JDK (17 testé) : `javac` dans le `PATH`, ou `JAVAC=/chemin/javac`.

Variables utiles : `VERSION_CODE`, `VERSION_NAME`, `KEYSTORE`, `KS_PASS`, `KS_ALIAS`.

## La clé de signature

La clé de cette application **ne doit jamais entrer dans le dépôt** : un magasin de clés public avec son mot de passe
permettrait à n'importe qui de signer une fausse mise à jour qui s'installerait par-dessus la vraie. Elle est gardée
hors du code (et dans le coffre du propriétaire du téléphone).

`build.sh` la cherche par défaut à `keystore/muqriwarsh.jks` **relativement au dossier de travail**, ou là où
`KEYSTORE`/`KS_PASS`/`KS_ALIAS` l'indiquent :

```bash
KEYSTORE=$HOME/keys/muqriwarsh.jks KS_PASS='…' KS_ALIAS=muqri ./build.sh
```

**À conserver précieusement.** Android refuse d'installer une mise à jour signée d'une autre clé : si celle-ci est
perdue, il faut désinstaller l'application (donc perdre l'historique local des séances) avant d'installer la version
suivante. Le `.gitignore` exclut `*.jks`, `*.keystore`, `*.p12`, `*.pfx` et les fichiers de propriétés de signature.

## Comment l'application se sert elle-même

1. `AssetServer` ouvre un `ServerSocket` sur `127.0.0.1`, au port 8734 (ou le suivant libre), et le mémorise dans les
   préférences : l'origine reste la même d'un lancement à l'autre, donc la clé Gemini et l'historique gardés en
   `localStorage` ne sont pas perdus.
2. La WebView charge `http://127.0.0.1:<port>/`. C'est une origine sûre pour Chromium : `getUserMedia` fonctionne.
3. La page demande le micro ; `onPermissionRequest` accorde `RESOURCE_AUDIO_CAPTURE` si Android a donné
   `RECORD_AUDIO`, et le demande au récitant la première fois sinon.
4. Les chemins sans extension (`/mushaf`, `/guide`) retombent sur `index.html`, comme le fait le Worker d'origine.
5. `/api/tafsir`, `/api/library`, `/api/sessions`, `/api/audio` sont répondus dans l'application : le tafsir depuis
   les fichiers embarqués s'ils sont là, la bibliothèque Shamela non (elle n'existe que sur l'ordinateur de l'auteur
   du projet d'origine), et aucune séance n'est envoyée à un serveur.

## Vérifier sur un téléphone

```bash
adb install -r build/muqriwarsh-1.0.0.apk
adb logcat -s MuqriWarsh          # ce que la page écrit dans la console
```
