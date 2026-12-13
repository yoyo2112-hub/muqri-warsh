# Ce qui a été testé, ce qui ne l'a pas été

Écrit le 13 décembre 2026. Sans téléphone Android sous la main, tout ce qui suit a été vérifié sur la machine de
construction ; ce qui exige un appareil est listé plus bas, sans être présenté comme fait.

## Vérifié ici

| Quoi | Comment | Résultat |
|---|---|---|
| L'application web se construit | `cd client && npm run build` (`tsc` + `vite`) | OK, 2 259 modules, `client/dist` = 43 Mo |
| L'interface française | capture d'écran de `dist` servi sur `http://127.0.0.1` (Chrome sans interface) | écran d'accueil, en-tête, clé, mushaf en français |
| L'interface arabe | même méthode | identique à l'original, sens de lecture de droite à gauche |
| Le choix de la langue | chargement sans langue enregistrée | écran de choix (français / arabe), puis mémorisé |
| L'APK se construit et se signe | `android/build.sh` (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`) | 12,6 Mo, signature vérifiée |
| Signature | `apksigner verify --print-certs` | schémas v2 et v3, un signataire, CN=Muqri Warsh |
| Contenu de l'APK | `aapt2 dump badging`, `unzip -l` | `dev.yusuf.muqriwarsh`, `minSdk 24`, `targetSdk 34`, `INTERNET` + `RECORD_AUDIO`, libellé « مُقرئ ورش » / « Muqriʾ Warsh », 1 349 fichiers, `classes.dex` présent |
| Les fichiers de la page sont bien dedans | les `assets/index-*.js|css` cités par `index.html` sont cherchés dans l'APK | trouvés |
| Le micro dans une WebView est possible | point d'entrée des jetons de Google interrogé avec l'en-tête `Origin: http://127.0.0.1:8734` | Google renvoie `access-control-allow-origin: http://127.0.0.1:8734` : la page peut obtenir son jeton depuis cette origine (`https://generativelanguage.googleapis.com/v1alpha/auth_tokens`) |

## À tester sur un vrai téléphone — non testé ici

1. **Installation** de l'APK, et ouverture (WebView qui charge `http://127.0.0.1:8734`).
2. **Autorisation du micro** : la demande système au premier appui sur le cercle, puis une session qui démarre.
3. **Une vraie séance** avec une vraie clé Gemini : écoute, silence quand c'est juste, « أعِد » à l'erreur,
   « افتح » quand on bloque.
4. **Le son** : volume, écho du haut-parleur dans le micro (le casque filaire ou Bluetooth règle la question),
   comportement en voiture.
5. **Le mode prière** : l'écran s'assombrit, reste allumé (l'application pose `FLAG_KEEP_SCREEN_ON`), et la séance
   survit à l'écran éteint puis rallumé.
6. **Les interruptions** : appel entrant, changement de réseau (Wi-Fi → 4G), passage en arrière-plan, retour.
7. **La persistance de la clé** après arrêt forcé de l'application et après mise à jour de l'APK.
8. **La qualité sur le Warsh** avec la voix du récitant : c'est le point le plus incertain (voir plus bas).
9. **Le rendu des polices du mushaf** (fichiers `woff2` chargés depuis `assets`), et le mode mushaf complet.

## Limites réelles

- **Dépendance à Internet.** La séance elle-même est un flux audio continu vers Google : sans réseau, pas de maître.
  Le reste (interface, textes des huit riwayat, polices, page du mushaf, historique local) fonctionne hors ligne.
- **Coût en jetons.** Le modèle par défaut est `gemini-3.8-live`. À la tarification publiée par Google
  (<https://ai.google.dev/gemini-api/docs/pricing>, consultée le 13 décembre 2026), l'audio d'entrée est facturé
  0,005 $/minute et l'audio de sortie 0,018 $/minute (offre payante ; l'offre gratuite est gratuite mais limitée en
  débit et peut être utilisée par Google pour améliorer ses produits). Autrement dit : **écouter coûte environ
  0,005 $/minute**, et le maître ne paie la sortie que quand il parle — une séance d'une heure où il intervient peu
  reste de l'ordre de quelques dizaines de centimes. C'est la structure du coût, pas une mesure : seul un essai avec
  votre clé donnera le chiffre de vos séances.
- **Latence.** Elle vient du réseau, de la détection de fin de phrase et du modèle. L'application coupe les tours aux
  pauses du récitant (`client/src/live/pauses.ts`) ; sur une bonne connexion, la réponse du maître arrive en général
  avant qu'on ait repris son souffle. Sur une connexion mauvaise, l'écran le dit (« الشبكة بطيئة… »). Aucune mesure
  n'a été faite ici.
- **Qualité sur le Warsh.** Le maître reçoit les règles du Warsh dans son instructions (`client/src/live/prompt.ts`)
  et le texte du mushaf de la riwaya ; ce qui est écrit à l'écran vient du mushaf, pas de la transcription. Une
  erreur de reconnaissance reste possible, surtout avec une voix qui ressemble peu à celle des enregistrements, et
  c'est le réglage le plus utile à faire sur un vrai téléphone.
- **Le tafsir d'Ibn Juzay et la bibliothèque Shamela** ne sont pas dans cette copie : les fichiers du tafsir ne sont
  pas dans le dépôt public, et la bibliothèque n'existe que sur l'ordinateur de l'auteur du projet d'origine. Le
  maître le dit au lieu d'échouer en silence.
- **Les séances ne sont enregistrées sur aucun serveur** : l'historique reste sur le téléphone (et se perd si les
  données de l'application sont effacées).
