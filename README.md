# مُقرئ ورش · Muqriʾ Warsh

**Un professeur de récitation du Coran, dans sa propre application Android, en riwaya Warsh par défaut.**
Il vous écoute réciter, se tait tant que vous êtes juste, dit « أعِد » à l'erreur, et ouvre quand vous bloquez.
Ce n'est pas un lecteur de Coran : c'est un maître qui écoute.

Cette application est une **version indépendante**, construite sur le projet libre
**[al-Musammiʿ](https://github.com/kmbenjel/musammi)** de Khalid Benjelloun (licence AGPL-3.0). Elle n'a aucun lien
avec l'application « islam » de son auteur, ni avec le domaine de démonstration de l'auteur : elle porte son propre
identifiant (`dev.yusuf.muqriwarsh`), son propre nom et sa propre icône, et tout son code tient dans ce dépôt.

| | |
|---|---|
| Nom | مُقرئ ورش (arabe) · Muqriʾ Warsh (français) |
| Identifiant | `dev.yusuf.muqriwarsh` |
| Version | 1.0.0 (code de version 1) |
| Android | 7.0 (API 24) et plus récent · cible API 34 |
| Langues de l'interface | **français** et **arabe** (le maître parle arabe, c'est le contenu) |
| Licence | AGPL-3.0 (voir [LICENCE et attribution](#licence-et-attribution)) |

## Ce qu'elle fait

- **Elle écoute et se tait.** Une récitation juste ne reçoit aucune réponse : pas de « أحسنت » à chaque verset.
- **« أعِد » à l'erreur**, un seul mot, par-dessus votre récitation, pour que vous corrigiez sur place.
- **Elle ouvre quand vous bloquez** : dites « افتح » et le maître souffle la suite, avec les mots du mushaf.
- **Warsh par défaut** (ورش عن نافع من طريق الأزرق), et sept autres riwayat du complexe du Roi Fahd si vous les demandez.
- **La prière** : dites « الله أكبر » ; l'écran s'assombrit mais reste allumé, l'erreur devient « سبحان الله », et
  l'ouverture vient d'elle-même quand vous vous arrêtez au milieu d'un verset.
- **La page du mushaf** au lieu de la conversation, si vous préférez lire sur la page.
- **L'examen** : « اختبرني » pour être interrogé sur ce que vous avez mémorisé.

Le détail complet des fonctions (et la spécification du maître) est dans le [README d'origine](README.upstream.md),
conservé tel quel.

## Installer sur le téléphone

1. Téléchargez l'APK signé depuis la page **Releases** de ce dépôt.
2. Ouvrez-le sur le téléphone ; Android demande d'autoriser l'installation depuis cette source, acceptez.
3. Au premier lancement, choisissez la langue (français ou arabe), puis collez votre **clé Gemini** :
   elle est gratuite sur [Google AI Studio](https://aistudio.google.com/apikey) (« Create API key »).
   La clé reste sur le téléphone ; elle n'est envoyée qu'à Google.
4. Touchez le cercle, dites ce que vous allez réciter (« سأقرأ سورة الملك »), et récitez.

L'application demande l'accès au microphone : c'est tout son objet. Sans cette autorisation elle ne peut rien faire.

## Comment c'est fait, et pourquoi

L'application web d'al-Musammiʿ (React + Vite) est **embarquée dans l'APK** et servie au téléphone par un petit
serveur HTTP écrit dans l'application, sur `127.0.0.1`. La WebView d'Android affiche cette copie locale.

Ce choix, plutôt que d'ouvrir le site de l'auteur dans une WebView :

- **Le micro.** `getUserMedia` exige une origine sûre. `file://` n'en est pas une ; `http://127.0.0.1` en est une pour
  Chromium. C'est la seule façon simple d'avoir le micro dans une WebView sans dépendre d'un domaine.
- **L'indépendance.** Rien ne passe par l'hébergement de l'auteur : pas de site tiers, pas de compte, pas de panne
  extérieure qui casse l'application. Les textes des huit riwayat, les polices du mushaf et le tafsir disponible sont
  dans l'APK.
- **La clé.** Elle est saisie dans l'application et gardée dans le stockage local de la page ; l'application la copie
  aussi dans ses préférences et la remet en place si besoin, pour qu'une mise à jour ne la perde pas.
- **Ce qui reste dehors.** Seule la session Gemini sort du téléphone, vers Google. Les points d'entrée que le site de
  l'auteur sert (`/api/tafsir`, `/api/library`, `/api/sessions`, `/api/audio`) sont répondus sur le téléphone :
  le tafsir s'il est présent dans les fichiers embarqués, la bibliothèque Shamela de l'auteur non (elle n'existe que
  sur son ordinateur), et les séances ne sont enregistrées sur aucun serveur — seulement sur le téléphone.

## Construire soi-même

Il faut Node.js 20+ et le SDK Android (`build-tools` et une plateforme, API 34 ou plus récente). Pas de Gradle : la
construction appelle directement `aapt2`, `javac`, `d8`, `zipalign` et `apksigner`.

```bash
git clone <ce dépôt> && cd muqri-warsh
(cd client && npm install && npm run build)          # l'application web, dans client/dist
cd android && ANDROID_SDK=/chemin/vers/sdk ./build.sh # -> android/build/muqriwarsh-1.0.0.apk
```

Voir [`android/README.md`](android/README.md) pour le détail, y compris la clé de signature.

## Ce qui a été testé, et ce qui ne l'a pas été

Voir [`TESTS.md`](TESTS.md) : la liste exacte de ce qui a été vérifié ici, de ce qui ne peut l'être que sur un vrai
téléphone, et les limites réelles (coût en jetons Gemini, latence, qualité sur le Warsh, dépendance à Internet).

## Licence et attribution

- Le code de ce dépôt est sous **AGPL-3.0**, comme le projet d'origine : [`LICENSE`](LICENSE) est conservé tel quel.
- Le projet d'origine est **al-Musammiʿ**, par **Khalid Benjelloun** : <https://github.com/kmbenjel/musammi>.
  Son README est conservé ([README.upstream.md](README.upstream.md)), ainsi que [`THIRD_PARTY.md`](THIRD_PARTY.md)
  (textes du mushaf du complexe du Roi Fahd, polices, tafsir d'Ibn Juzay, enregistrements de mp3quran.net).
- Ce qui a changé dans cette version est listé dans [`CHANGES.md`](CHANGES.md).
- L'application est un logiciel libre : si vous la modifiez et la distribuez, vous devez publier vos modifications
  sous la même licence, et laisser à quiconque utilise le service l'accès au code correspondant.

Ni ce dépôt ni cette application ne sont affiliés à Google. Gemini est un service de Google ; la clé est la vôtre, et
l'offre gratuite de Google peut être utilisée par Google pour améliorer ses produits (voir la note dans
l'application, à l'écran de la clé).
