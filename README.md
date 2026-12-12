# RMI PeerChat

Application de messagerie instantanée **Peer-to-Peer (P2P)** en Java, construite autour de **Java RMI** pour la communication réseau et **Swing** pour l'interface graphique.

Chaque instance joue à la fois le rôle de client **et** de serveur : aucun serveur central n'est nécessaire. Deux utilisateurs sur deux ordinateurs différents peuvent discuter directement en temps réel, en privé ou en groupe.

---

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Organisation du code](#organisation-du-code)
- [Prérequis](#prérequis)
- [Lancer l'application](#lancer-lapplication)
- [Comprendre les adresses IP](#comprendre-les-adresses-ip)
- [Tester sur deux ordinateurs](#tester-sur-deux-ordinateurs)
- [Tester seul sur le même ordinateur](#tester-seul-sur-le-même-ordinateur)
- [Utiliser les discussions de groupe](#utiliser-les-discussions-de-groupe)
- [Transfert de fichiers et historique](#transfert-de-fichiers-et-historique)
- [Lancer avec Docker](#lancer-avec-docker)
- [Intégration continue (GitHub Actions)](#intégration-continue-github-actions)
- [Dépannage](#dépannage)

---

## Fonctionnalités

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

## Organisation du code

.
├── Main.java # Point d'entrée : lance l'interface graphique
├── src/
│ ├── model/
│ │ └── Message.java # Message sérialisable (id, auteur, contenu   heure, fichier)
│ ├── rmi/
│ │ ├── ChatService.java # Interface RMI (contrat distant)
│ │ ├── ChatServiceImpl.java # Implémentation du service + interface ChatListener
│ │ └── RMIManager.java # Registre local, liste des pairs, gestion du groupe
│ └── ui/
│ ├── ConnectionFrame.java # Fenêtre de configuration et de connexion
│ └── ChatFrame.java # Fenêtre principale de discussion
├── fichiers_recus/ # (créé automatiquement) fichiers échangés
├── historique_<utilisateur>.txt # (créé automatiquement) historique local
├── Dockerfile # Image Docker pour exécuter l'application
├── .github/workflows/build.yml # CI : compilation et packaging automatiques
└── README.md





- **`Main.java`** : point d'entrée qui instancie `ConnectionFrame`.

- **`Message`** : implémente `Serializable` pour pouvoir voyager sur le réseau. Porte un identifiant unique (`UUID`) qui sert à la modification et à la suppression.

- **`ChatService`** : l'interface RMI qui définit les actions disponibles à distance — envoi de message, notification de frappe, édition, suppression, changement de photo, synchronisation de groupe.

- **`ChatServiceImpl`** : reçoit les appels RMI et les relaie à l'interface graphique via `ChatListener`. Toutes les méthodes de notification sont `default` dans le listener, ce qui évite d'avoir à les implémenter dans `ConnectionFrame`.

- **`RMIManager`** : démarre le registre RMI local, conserve la liste des pairs (`remoteServices`), gère le nom du groupe, la liste des membres (`Nom|IP|Port`) et la liste des admins. Il déduplique sur le nom ou le couple IP:Port.

- **`ConnectionFrame`** : saisie du pseudo, du port local, de l'IP/port distant. Propose aussi une reconnexion rapide après déconnexion.

- **`ChatFrame`** : interface principale — bulles arrondies, indicateur de frappe animé, menu contextuel, boutons `+ Groupe`, `👥 Membres`, `📜`, avatar cliquable.

---

## Prérequis

- **Java 11 ou supérieur** (`java -version` pour vérifier).

- Aucune dépendance externe : tout repose sur la bibliothèque standard (RMI, Swing, `ImageIO`, `Files`).

- Pour les tests sur deux machines : les deux PC sur le même réseau local et le pare-feu autorisant Java (ou au moins les ports utilisés).

---

## Lancer l'application

### Option 1 — Avec le fichier exécutable (le plus simple)

Un fichier `RMIChat.jar` est déjà prêt à la racine du projet :

```bash
java -jar RMIChat.jar

### Option 2 — Recompiler depuis le code source

**Sous Windows (PowerShell) :**

```powershell
mkdir out -Force
javac -d out (Get-ChildItem -Recurse -Filter *.java).FullName
jar cfe RMIChat.jar Main -C out .
java -jar RMIChat.jar
```

**Sous Linux / macOS :**

```bash
mkdir -p out
javac -d out $(find . -name "*.java")
jar cfe RMIChat.jar Main -C out .
java -jar RMIChat.jar
```

---

## Comprendre les adresses IP

- **Adresse IP locale** : c'est l'adresse IP réelle de votre machine sur le réseau. Elle est détectée et pré-remplie au lancement.
- **Adresse IP distante** : initialisée à `127.0.0.1` par défaut, car l'application ne peut pas deviner l'adresse du correspondant. Il faut la remplacer par l'IP locale de l'autre ordinateur (ou la laisser à `127.0.0.1` pour un test sur le même PC).

---

## Tester sur deux ordinateurs

1. Connecter les deux PC sur le même réseau Wi-Fi ou local, et vérifier que le pare-feu autorise Java.
2. Lancer `RMIChat.jar` sur chaque machine. L'adresse IP locale s'affiche automatiquement.
3. Sur chaque PC : saisir son nom d'utilisateur, puis cliquer sur **Démarrer le service RMI** (port `1099` par exemple).
4. Renseigner l'adresse IP locale et le port de l'autre PC dans le champ **Adresse IP distante**, puis cliquer sur **Établir la connexion P2P**.

---

## Tester seul sur le même ordinateur

Comme le terminal reste occupé tant que la première fenêtre est ouverte, il existe deux méthodes simples pour lancer deux instances en parallèle :

- **Depuis VS Code (recommandé)** : ouvrir `Main.java`, cliquer une première fois sur **Run** au-dessus de `main`, puis cliquer une seconde fois pour ouvrir la deuxième fenêtre.
- **Depuis le terminal** : ouvrir deux onglets de terminal (`+` dans VS Code) et exécuter `java -jar RMIChat.jar` dans chacun.

Une fois les deux fenêtres ouvertes, laisser `127.0.0.1` comme adresse distante, mais utiliser **deux ports locaux différents** (par exemple `1099` pour la première fenêtre et `1100` pour la seconde).

---

## Utiliser les discussions de groupe

1. Sur la fenêtre de chat, cliquer sur **+ Groupe**.
2. Si aucun groupe n'existe encore, saisir un nom (par exemple `Groupe Master DevOps`). Le créateur devient automatiquement **admin**.
3. Saisir l'IP et le port d'un participant à ajouter. L'application refuse l'auto-invitation et les doublons.
4. La liste complète des membres et des admins est diffusée à tous les participants. Les membres déjà présents se relient silencieusement entre eux.
5. Pour promouvoir un membre : cliquer sur **👥 Membres**, sélectionner la personne, confirmer. La nouvelle liste est synchronisée partout.

Le bouton **+ Groupe** n'est visible que pour les administrateurs du groupe : les membres simples peuvent discuter mais pas inviter.

---

## Transfert de fichiers et historique

- **Envoyer un fichier** : cliquer sur le trombone `📎` dans la barre de saisie. Les fichiers de plus de 5 Mo sont refusés pour rester dans les limites raisonnables de RMI.
- **Recevoir un fichier** : la bulle reçue devient cliquable. Un clic ouvre une boîte de dialogue pour enregistrer le fichier où vous voulez.
- **Sauvegarde automatique** : chaque fichier envoyé ou reçu est copié dans `fichiers_recus/` (créé au premier usage). L'historique texte `historique_<utilisateur>.txt` est mis à jour à chaque message.
- **Consulter l'historique** : cliquer sur **📜** dans l'en-tête. La fenêtre affiche tout l'historique texte, et si `fichiers_recus/` contient des fichiers, une liste déroulante permet d'en choisir un et de l'enregistrer ailleurs.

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
- Vérifier que `java -version` renvoie au moins la version 11.

**Deux instances sur le même PC se bloquent**

- Utiliser deux ports locaux **différents** (`1099` et `1100` par exemple).
- Lancer chaque instance dans un terminal séparé, ou via le bouton **Run** de VS Code.

**Les fichiers ne s'enregistrent pas**

- Vérifier que le dossier de travail contient les droits d'écriture.
- Le dossier `fichiers_recus/` est créé automatiquement au premier fichier échangé ; s'il n'apparaît pas, vérifier qu'aucune exception n'est levée dans la console.

**Le groupe ne se synchronise pas**

- Vérifier que tous les participants ont bien reçu le premier `syncGroupInfo` (visible dans la console si vous ajoutez des traces).
- En cas de doute, un admin peut promouvoir un membre puis annuler : la diffusion de `syncGroupInfo` force une re-synchronisation de l'ensemble.

---

*Projet réalisé dans le cadre du cursus Master DevOps — Java RMI + Swing.*