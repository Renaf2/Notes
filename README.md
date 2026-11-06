# Notes

**Application Android de prise de notes, 100 % hors ligne.**
Vos notes restent sur votre téléphone, en fichiers Markdown lisibles, sans compte ni serveur.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Hors ligne](https://img.shields.io/badge/Hors%20ligne-oui-2A6F61)

<p align="center">
  <img src="docs/accueil-classique.png" width="22%" alt="Accueil, style Classique" />
  <img src="docs/accueil-postit.png" width="22%" alt="Accueil, style Post-it" />
  <img src="docs/accueil-tableau.png" width="22%" alt="Accueil, style Tableau" />
  <img src="docs/accueil-ardoise.png" width="22%" alt="Accueil, style Ardoise blanche" />
</p>

## Fonctionnalités

**Écrire**
- Éditeur Markdown avec barre de mise en forme : titres, gras, italique, listes, cases à cocher, citations, code, liens.
- Mode « Aperçu » avec rendu Markdown. Les cases à cocher se cochent directement dans l'aperçu.
- Enregistrement automatique, compteur de mots.

**Organiser**
- Dossiers : création, renommage, suppression (les notes d'un dossier supprimé sont conservées).
- Notes épinglées, recherche plein texte, sélection multiple par appui long.
- Tri par dernière modification, date de création ou titre.

**Ne rien oublier**
- Rappels avec date et heure : une notification s'affiche même application fermée.
- Les rappels sont reprogrammés après un redémarrage du téléphone.

**Partager**
- Une note se partage en texte.
- Plusieurs notes se partagent en fichiers `.md`.
- Export de toutes les notes dans un dossier au choix, et import de fichiers `.md` ou `.txt`.

**Personnaliser**
- Thème clair, sombre ou automatique.
- Taille du texte réglable de 80 à 160 %.
- Disposition en liste ou en grille.
- Apparence des notes à l'accueil :

| Style | Rendu |
|---|---|
| Classique | Cartes sobres, titres en serif |
| Post-it | Notes colorées légèrement inclinées, écriture manuscrite |
| Tableau | Tableau noir ou vert avec cadre en bois, écriture à la craie (6 couleurs) |
| Ardoise blanche | Cadre aluminium, écriture au feutre (6 couleurs) |

## Vos données

Chaque note est un fichier texte dans le stockage privé de l'application :

```
files/notes/<id>.md
files/folders.json
```

Un court en-tête décrit la note, puis vient le texte Markdown :

```markdown
---
title: Courses
pinned: true
created: 1762410000000
folder: 3f9a1c2b7d10
reminder: 1762500000000
---
- [ ] Pain
- [ ] Lait
```

Aucune donnée ne quitte le téléphone, sauf quand vous partagez ou exportez une note vous-même. L'application ne demande pas la permission Internet.

## Installation

### Depuis Android Studio

Prérequis : Android Studio récent (Koala ou plus), JDK 17 (fourni avec Android Studio), connexion Internet pour la première synchronisation Gradle.

1. Cloner le dépôt :
   ```bash
   git clone https://github.com/<votre-compte>/Notes.git
   ```
2. Ouvrir le dossier dans Android Studio (*File > Open*) et attendre la fin de la synchronisation Gradle.
3. Brancher un téléphone avec le débogage USB activé, ou lancer un émulateur, puis cliquer sur **Run**.

### Générer un APK

*Build > Build Bundle(s) / APK(s) > Build APK(s)*, ou en ligne de commande :

```bash
./gradlew assembleDebug
```

L'APK est produit dans `app/build/outputs/apk/debug/`.

## Pile technique

| Élément | Version |
|---|---|
| Langage | Kotlin 2.0.20 |
| Interface | Jetpack Compose, Material 3 (BOM 2024.09.00) |
| Android Gradle Plugin | 8.5.2 |
| Gradle | 8.7 |
| minSdk / targetSdk | 26 (Android 8.0) / 34 |

Aucune bibliothèque tierce en dehors d'AndroidX : le Markdown, l'export et les rappels sont écrits à la main.

## Structure du projet

```
app/src/main/java/com/carnet/notes/
├── MainActivity.kt       Point d'entrée, thème, ouverture depuis une notification
├── NotesViewModel.kt     État de l'application : notes, dossiers, sélection, réglages
├── NoteStore.kt          Lecture et écriture des fichiers .md et des dossiers
├── Settings.kt           Réglages (thème, tri, disposition, style) dans SharedPreferences
├── Screens.kt            Accueil, éditeur, boîte de dialogue de rappel
├── SettingsScreen.kt     Écran des paramètres avec aperçu en direct
├── HomeStyle.kt          Styles d'accueil : classique, post-it, tableau, ardoise
├── Markdown.kt           Rendu Markdown pour l'aperçu
├── Reminders.kt          Alarmes, notifications, reprogrammation au démarrage
├── Share.kt              Partage de notes (texte ou fichiers .md)
└── Theme.kt              Couleurs claires et sombres
docs/                     Captures d'écran du README
```

### Ajouter un style d'accueil

1. Ajouter une valeur à `NoteStyle` dans `Settings.kt`.
2. Définir sa palette dans `rememberHomePalette` et son rendu dans `NoteCard` (`HomeStyle.kt`).
3. Ajouter son nom dans la liste de choix de `SettingsScreen.kt`.

## Permissions

| Permission | Pourquoi |
|---|---|
| `POST_NOTIFICATIONS` | Afficher les rappels (Android 13 et plus) |
| `SCHEDULE_EXACT_ALARM` | Déclencher les rappels à l'heure exacte (Android 12 et plus) |
| `RECEIVE_BOOT_COMPLETED` | Reprogrammer les rappels après un redémarrage |

Sans l'autorisation d'alarmes précises, les rappels fonctionnent encore mais peuvent être retardés de quelques minutes.

## Dépannage

**La synchronisation Gradle échoue avec « could not resolve plugin artifact »**
Gradle n'a pas pu télécharger un plugin. Vérifiez que le mode hors ligne est désactivé (panneau Gradle), que `repo.maven.apache.org` et `plugins.gradle.org` sont accessibles (VPN, antivirus ou proxy en cause), puis relancez la synchronisation.

**Les rappels arrivent en retard**
Autorisez les alarmes précises dans *Paramètres > Rappels*, et vérifiez que l'économie de batterie n'est pas restreinte pour l'application.

## Pistes d'évolution

- Recherche dans les dossiers imbriqués
- Pièces jointes et images
- Sauvegarde automatique vers un dossier choisi
- Widget d'écran d'accueil
- Styles d'accueil supplémentaires (kraft, cahier à lignes)

## Licence

À définir. Ajoutez un fichier `LICENSE` à la racine du dépôt (par exemple MIT) puis complétez cette section.
