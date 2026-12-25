# Mes droits

Appli Android pour exercer ses droits sur ses données personnelles (RGPD), sans compte ni serveur.

<img src="docs/demandes.png" width="30%" alt="Les demandes et leurs délais"> <img src="docs/nouvelle-demande.png" width="30%" alt="Nouvelle demande"> <img src="docs/lettre.png" width="30%" alt="La lettre prête à envoyer">

*Captures faites avec des données de démonstration.*

- **Cinq demandes** : savoir ce qu'un organisme a sur toi (accès, article 15), faire supprimer tes données (effacement, article 17), ne plus recevoir de publicité (opposition à la prospection, article 21), corriger des données fausses (rectification, article 16), récupérer tes données dans un fichier (portabilité, article 20).
- **La lettre est écrite pour toi**, avec ton identité, ton identifiant chez l'organisme et tes précisions, d'après le RGPD et les modèles de la CNIL : envoi par mail, copie, ou PDF à imprimer pour un recommandé.
- **Le délai est suivi** : un mois après l'envoi (trois si l'organisme annonce une prolongation, article 12.3). Une notification prévient quand il est dépassé.
- **Relance et CNIL** : lettre de relance qui reprend la demande initiale, puis résumé prêt à copier pour une plainte en ligne sur cnil.fr.
- **Clair ou sombre** : l'appli suit le réglage du téléphone, ou celui choisi dans Profil › Apparence.

Tes demandes et ton identité restent sur le téléphone (exclues des sauvegardes d'Android). L'appli ne se connecte à Internet que pour chercher ses propres mises à jour sur GitHub.

Ce n'est pas un avis juridique.

## Installer

Télécharger l'APK de la [dernière version](https://github.com/TmzVQS/MesDroits/releases/latest). Les mises à jour se font ensuite depuis l'appli (Profil, puis « Mises à jour et à propos »).

## Compiler

```
./gradlew assembleDebug        # appli de test (app.mesdroits.debug)
./gradlew testDebugUnitTest    # lettres, délais, sauvegarde JSON
```

Publication : `scripts/release.sh x.y.z "notes"` (clé de signature locale, jamais versionnée).

## Licence

GPL-3.0
