# RMI PeerChat

Application de messagerie instantanée Peer-to-Peer (P2P) en Java (Java RMI et Swing), permettant à plusieurs utilisateurs sur des machines distinctes de communiquer directement en temps réel (en privé ou en groupe) sans serveur central.

---

## Sommaire

- [Commandes d'installation et de lancement](#commandes-dinstallation-et-de-lancement)
- [Comment trouver et saisir les adresses IP](#comment-trouver-et-saisir-les-adresses-ip)
- [Tests à effectuer](#tests-à-effectuer)
- [Fonctionnalités détaillées](#fonctionnalités-détaillées)
- [Lancer avec Docker](#lancer-avec-docker)
- [Intégration continue (GitHub Actions)](#intégration-continue-github-actions)
- [Dépannage](#dépannage)

---

## Commandes d'installation et de lancement

### Sur Windows (PowerShell)

1. Cloner le projet :

```powershell
git clone https://github.com/Amr-hash-star/Java-RMI-PeerChat.git
cd Java-RMI-PeerChat
```

2. Lancer directement l'application (avec le `.jar` fourni) :

```powershell
java -jar RMIChat.jar
```

3. (Optionnel) Recompiler le projet depuis les sources (compatible Java 17+) :

```powershell
Remove-Item -Recurse -Force out -ErrorAction SilentlyContinue
mkdir out
javac --release 17 -d out (Get-ChildItem -Recurse -Filter *.java).FullName
jar cfe RMIChat.jar Main -C out .
java -jar RMIChat.jar
```

### Sur Linux (Kali Linux / Ubuntu / Debian)

1. Vérifier que Java est installé (version 17 minimum) :

```bash
java -version
```

> Si Java n'est pas installé : `sudo apt update && sudo apt install -y default-jre`

2. Cloner le dépôt et lancer l'application :

```bash
git clone https://github.com/Amr-hash-star/Java-RMI-PeerChat.git
cd Java-RMI-PeerChat
java -jar RMIChat.jar
```

---

## Comment trouver et saisir les adresses IP

### Récupérer l'adresse IP de chaque machine

- **Sur Windows** : ouvrir un terminal et taper `ipconfig`. Repérer la ligne **Adresse IPv4** de la carte Wi-Fi ou Ethernet active (ex. `<IP_WINDOWS>`). Ne pas utiliser l'IP d'une carte virtuelle comme VirtualBox (`192.168.56.1`).
- **Sur Linux (ou VM Kali Linux)** : ouvrir un terminal et taper `ip a`. Repérer l'adresse `inet` de l'interface réseau active `eth0` ou `wlan0` (ex. `<IP_LINUX>`).

> **Note** : si vous utilisez une machine virtuelle, configurer sa carte réseau en **Accès par pont / Bridged Adapter** afin qu'elle obtienne une IP sur le même réseau local que l'hôte.

### Règles de saisie dans l'interface

- **Adresse IP locale** : entrer l'adresse IPv4 de la machine sur laquelle la fenêtre est ouverte.
- **Adresse IP distante** : entrer l'adresse IPv4 de l'autre machine avec laquelle vous souhaitez communiquer.
- **Autorisation réseau** : désactiver temporairement le pare-feu (ou autoriser Java sur le port `1099`) afin que les deux machines puissent se joindre.

---

## Tests à effectuer

### Test 1 — Communication P2P entre deux machines (ex. Windows et Linux)

1. **Sur la Machine A (ex. Windows)** :
   - Nom d'utilisateur : `Utilisateur_A`
   - Adresse IP locale : `<IP_MACHINE_A>`
   - Port RMI local : `1099`
   - Cliquer sur **Démarrer le service RMI**.

2. **Sur la Machine B (ex. Kali Linux)** :
   - Nom d'utilisateur : `Utilisateur_B`
   - Adresse IP locale : `<IP_MACHINE_B>`
   - Port RMI local : `1099`
   - Cliquer sur **Démarrer le service RMI**.
   - Adresse IP distante : `<IP_MACHINE_A>`
   - Port RMI distant : `1099`
   - Cliquer sur **Établir la connexion P2P**.

3. **Vérifications** :
   - La fenêtre de discussion s'ouvre automatiquement sur les deux postes.
   - Envoyer un message dans les deux sens : vérifier l'horodatage, le bip sonore, l'indicateur de frappe (`...`) et les coches de lecture (`✓✓` gris à l'envoi, vert à la réponse).

### Test 2 — Discussion de groupe et rôles Administrateur (3 utilisateurs)

> Il est possible d'ouvrir une 3ᵉ instance sur l'une des deux machines en utilisant un port local différent, par exemple `1100`.

1. Une fois la discussion ouverte entre Utilisateur A et Utilisateur B, cliquer sur **+ Groupe** chez Utilisateur A.
2. Saisir un nom de groupe : Utilisateur A devient automatiquement **Administrateur**.
3. Saisir l'adresse IP et le port (`1100`) du 3ᵉ participant (Utilisateur C) : il rejoint automatiquement le groupe.
4. **Vérifications** :
   - Les 3 participants voient le nom du groupe et peuvent s'envoyer des messages simultanément.
   - Le bouton **+ Groupe** est masqué chez les membres non-administrateurs.
   - Cliquer sur **👥 Membres** chez l'administrateur pour promouvoir un autre membre en administrateur.

### Test 3 — Transfert de fichiers, historique et gestion d'erreurs

1. **Envoi de fichier (📎)** : cliquer sur le trombone pour envoyer une image ou un PDF (< 5 Mo), puis cliquer sur la bulle reçue chez le correspondant pour l'enregistrer.
2. **Historique local (📜)** : cliquer sur l'icône d'historique en haut à droite pour lire la conversation sauvegardée sur le disque et télécharger les fichiers échangés.
3. **Gestion d'erreurs** : tester une connexion vers une IP incorrecte ou un port arrêté pour vérifier l'affichage d'un message d'erreur clair sans blocage.
4. **Déconnexion et reconnexion** : cliquer sur **Déconnexion**, vérifier la notification chez le correspondant, puis cliquer à nouveau sur **Établir la connexion P2P** pour reprendre la session avec l'historique conservé.

---

## Fonctionnalités détaillées

### Messagerie

- **Connexion directe P2P** : il suffit de saisir l'adresse IP et le port du correspondant pour démarrer la discussion.
- **Messages en temps réel** avec l'heure d'envoi et un accusé de réception : `✓✓` gris à l'envoi, puis vert dès que le correspondant répond.
- **Indicateur de frappe** : le statut affiche `...` en direct quand l'autre personne est en train d'écrire.
- **Modification et suppression** : un clic droit sur l'un de ses propres messages permet de le corriger ou de le supprimer chez les deux utilisateurs.
- **Notification sonore** à la réception d'un nouveau message.
- **Photo de profil** : un clic sur son avatar permet de choisir une image, qui s'affiche automatiquement chez le correspondant.
- **Déconnexion propre** : l'autre utilisateur est prévenu lorsqu'on quitte la conversation.

### Discussions de groupe

- **Création de groupe nommé** : le premier utilisateur qui ajoute un pair devient automatiquement administrateur.
- **Gestion des membres et des administrateurs** : un admin peut promouvoir un membre en admin via le bouton **👥 Membres**.
- **Synchronisation complète** : le nom du groupe, la liste des membres et celle des admins sont diffusés à tous les participants via `syncGroupInfo`.
- **Connexions silencieuses** entre membres : Youssef et Sara se relient automatiquement en arrière-plan, sans boucle de notifications.
- **Le chat n'est jamais bloqué** par le départ d'un membre : les autres continuent de discuter normalement.
- **Re-synchronisation au retour d'un membre** : celui qui revient reçoit immédiatement l'état complet du groupe.

### Fichiers et historique

- **Envoi de fichiers et d'images** (limite de 5 Mo par fichier pour rester compatible avec RMI).
- **Sauvegarde automatique** de chaque fichier reçu ou envoyé dans le dossier local `fichiers_recus/`.
- **Historique local** au format texte (`historique_<utilisateur>.txt`) consultable depuis le bouton **📜**.
- **Téléchargement sélectif** : la fenêtre d'historique propose une liste déroulante des fichiers sauvegardés et un bouton pour les enregistrer où l'on veut.

---

## Lancer avec Docker

Un `Dockerfile` est fourni pour exécuter l'application dans un conteneur. Cela peut être utile pour tester rapidement sans installer Java sur la machine hôte.

**Construire l'image :**

```bash
docker build -t rmi-peerchat .
```

**Lancer le conteneur (avec affichage graphique) :**

```bash
docker run --rm -it \
  -e DISPLAY=$DISPLAY \
  -v /tmp/.X11-unix:/tmp/.X11-unix \
  -p 1099:1099 \
  rmi-peerchat
```

> **Note** : l'affichage graphique dans Docker dépend de la plateforme. Sur Linux, la commande ci-dessus fonctionne avec X11. Sur Windows et macOS, il est généralement plus simple de lancer l'application directement sur l'hôte, ou d'utiliser un serveur X comme XQuartz (macOS) ou VcXsrv (Windows).

---

## Intégration continue (GitHub Actions)

Un workflow est fourni dans `.github/workflows/build.yml`. À chaque `push` et à chaque `pull request` sur `main`, il :

1. installe un JDK 17 sur l'environnement d'exécution ;
2. compile l'ensemble des sources dans `out/` ;
3. construit le fichier `RMIChat.jar` ;
4. publie le JAR comme artefact téléchargeable depuis l'onglet **Actions** du dépôt.

Cela permet de vérifier automatiquement que le code compile après chaque modification, et de récupérer un exécutable prêt à l'emploi sans avoir à installer Java localement.

---

## Dépannage

**« Impossible de joindre le correspondant »**

- Vérifier que les deux machines sont sur le même réseau.
- Vérifier que l'adresse IP distante et le port correspondent bien à ceux affichés sur l'autre PC.
- Vérifier que le pare-feu autorise Java (ou les ports utilisés) sur les deux machines.

**L'application ne démarre pas sous Linux**

- Installer un JRE : `sudo apt install default-jre` (Debian/Ubuntu) ou équivalent.
- Vérifier que `java -version` renvoie au moins la version 11 (idéalement 17).

**Deux instances sur le même PC se bloquent**

- Utiliser deux ports locaux **différents** (`1099` et `1100` par exemple).
- Lancer chaque instance dans un terminal séparé, ou via le bouton **Run** de VS Code.

**Les fichiers ne s'enregistrent pas**

- Vérifier que le dossier de travail contient les droits d'écriture.
- Le dossier `fichiers_recus/` est créé automatiquement au premier fichier échangé ; s'il n'apparaît pas, vérifier qu'aucune exception n'est levée dans la console.

**Le groupe ne se synchronise pas**

- Vérifier que tous les participants ont bien reçu le premier `syncGroupInfo` (visible dans la console si vous ajoutez des traces).
- En cas de doute, un admin peut promouvoir un membre puis annuler : la diffusion de `syncGroupInfo` force une re-synchronisation de l'ensemble.


  ## Démonstration Vidéo

[Voir la vidéo de démonstration pratique]


---

*Projet réalisé dans le cadre du cursus Master DevOps — Java RMI + Swing.*
