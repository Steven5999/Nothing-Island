# Nothing Island

Île dynamique pour Nothing Phone, design Nothing (noir, blanc, rouge, police matricielle).

## Premier build (PC Windows, cmd)
1. Installe Android Studio (SDK inclus) et Git. Optionnel : `winget install Gradle.Gradle` et `winget install GitHub.cli`.
2. Dans `gradle.properties`, remplace `githubRepo=TON_PSEUDO/NothingIsland` par ton repo.
3. `build.bat`            -> APK debug dans `dist\`
   `build.bat install`    -> build + `adb install -r`
   `build.bat release`    -> APK signé (crée `nothingisland.jks` au 1er lancement, GARDE-LE)

## Publier une mise à jour
`gh auth login` (une fois), puis `publish.bat` (ou `publish.bat 1.1.0`) : monte la version automatiquement, build, push, crée la release GitHub avec l'APK.
Dans l'app, onglet MAJ : vérifie, télécharge et installe.
(Repo privé : l'API GitHub exige un token, le plus simple est un repo public pour les releases.)

## Police Nothing
Ajoute `app/src/main/res/font/ndot.ttf` (Ndot 57 ou la police libre "Doto") : elle est utilisée partout automatiquement.

## Réglages de base (v1.9.1)
Position X 0 · Y 13 · Largeur 20 · Hauteur 16 · Taille globale 75 % · Marge caméra 4 ·
Island max 40 % · Marge d'écran 24 · Carte 310 × 160 dp.
Ils sont définis dans `Defaults` (Model.kt). Sur une installation existante, les valeurs déjà enregistrées
priment : ouvre « Taille et position » puis « Tout réinitialiser » pour appliquer les réglages de base.

## Animations
`Motion.kt` regroupe le langage de mouvement : ressorts (`SpringInterp`), courbes (`Motion.EMPH/STD/EXIT`)
et le texte « décodé » comme un afficheur à points (`Scramble` côté Island, `ScrambleText` / `RollText` dans l'appli).
