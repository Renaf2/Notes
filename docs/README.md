# Images du README

Ce dossier contient les captures d'écran affichées dans le `README.md` à la racine du dépôt.

Les images actuelles sont des **images d'attente**. Pour les remplacer, gardez exactement les mêmes noms de fichier :

| Fichier | Capture à faire |
|---|---|
| `accueil-classique.png` | Accueil, style Classique |
| `accueil-postit.png` | Accueil, style Post-it |
| `accueil-tableau.png` | Accueil, style Tableau (noir ou vert) |
| `accueil-ardoise.png` | Accueil, style Ardoise blanche |

## Faire une capture sur le téléphone

Boutons Marche + Volume bas, puis copiez les images sur le PC. Avec un téléphone branché en USB :

```bash
adb exec-out screencap -p > docs/accueil-postit.png
```

Format conseillé : PNG, environ 540 px de large (le README les affiche en 22 % de la largeur).
