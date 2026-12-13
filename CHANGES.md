# Ce que cette version change

Version indépendante construite sur **al-Musammiʿ** (<https://github.com/kmbenjel/musammi>), AGPL-3.0.
Les modifications sont datées comme le demande la licence (§5) : ce fichier est l'avis de modification.

## 2026-12-13 — version 1.0.0

### Interface bilingue (français / arabe)
- `client/src/i18n.ts` (nouveau) : tout le texte d'interface passe par `t('…')`, la chaîne arabe servant de clé.
  Français quand l'interface est en français, arabe sinon — une entrée manquante laisse la ligne en arabe, elle ne
  casse rien. Le Coran, les noms des riwayat et les paroles du maître ne sont pas de l'interface : ils restent en
  arabe dans les deux langues.
- `client/src/main.tsx` : choix de la langue au premier lancement (`LangGate`), mémorisé sur l'appareil.
- `client/src/App.tsx` : bouton de langue dans l'en-tête ; toutes les chaînes visibles passent par `t()`.
- `client/src/KeySheet.tsx` : écran de la clé traduit (réécrit).
- `client/src/mushaf/MushafScreen.tsx` : écran du mushaf traduit.
- `client/src/index.css` : styles du choix de langue, et sens de lecture par langue (`dir`), l'arabe et la
  récitation restant de droite à gauche à l'intérieur d'une page française.
- `?lang=fr` / `?lang=ar` choisit l'interface par lien.

### Application Android (`android/`, nouveau)
- `AndroidManifest.xml` : `dev.yusuf.muqriwarsh`, permissions `INTERNET` et `RECORD_AUDIO`, `minSdk 24`,
  `targetSdk 34`, trafic en clair limité à `127.0.0.1` (`res/xml/network_security_config.xml`).
- `MainActivity.java` : WebView sur la copie locale de l'application, autorisation du micro accordée à la page,
  écran maintenu allumé (mode prière), clé Gemini recopiée dans les préférences de l'application, journal de la
  page dans `adb logcat -s MuqriWarsh`.
- `AssetServer.java` : le serveur local qui sert `assets/www` (l'application construite) sur `127.0.0.1`, port fixe
  mémorisé pour que l'origine — donc la clé et l'historique — survive aux redémarrages ; et les points d'entrée
  `/api/…` que le site de l'auteur sert depuis un Worker Cloudflare, répondus ici depuis les fichiers embarqués.
- `icon.py` : l'icône (arche de mihrab et point d'encre) et ses déclinaisons, dont l'icône adaptative.
- `build.sh` : construction de l'APK signé avec les outils du SDK (`aapt2`, `javac`, `d8`, `zipalign`,
  `apksigner`), sans Gradle et sans réseau.

### Corrections de construction
- `client/package.json` : `lucide-react` porté à `1.91.0` — la version résolue par `^1.16.0` n'a pas de fichier de
  types et fait échouer `tsc`. `@google/genai` reste fourni par la racine du dépôt (résolution Node), comme avant.

### Ce qui n'est pas modifié
Le maître, sa spécification, la piste audio, le suivi de position, le mushaf, les données des riwayat, la licence :
inchangés. Voir le README d'origine, `README.upstream.md`.
