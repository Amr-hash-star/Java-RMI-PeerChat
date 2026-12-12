RMI PeerChat :

Application de messagerie instantanée Peer-to-Peer (P2P) réalisée en Java avec Java RMI et Swing.

L'objectif du projet est de permettre à deux utilisateurs sur deux ordinateurs différents de discuter directement en temps réel, sans passer par un serveur central. Chaque instance lancée joue à la fois le rôle de client et de serveur.


Fonctionnalités :

• Connexion directe P2P : il suffit d'entrer l'adresse IP et le port du correspondant pour lancer la discussion.

• Messages en temps réel : affichage de l'heure d'envoi et des accusés de réception (✓✓ gris à l'envoi, puis vert dès que le correspondant répond).

• Indicateur de frappe : affiche ... en direct quand l'autre personne est en train d'écrire.

• Modification et suppression : un clic droit sur l'un de ses propres messages permet de le corriger ou de le supprimer chez les deux utilisateurs.

• Photo de profil : un clic sur son avatar permet de choisir une image qui s'affiche automatiquement chez le correspondant.

• Déconnexion propre : prévient l'autre utilisateur lorsqu'on quitte la conversation.


Organisation du code

• Main.java : point d'entrée qui lance l'interface graphique.

• src/model/Message.java : représente un message (identifiant unique, auteur, texte, heure). Implémente Serializable pour pouvoir voyager sur le réseau.

• src/rmi/ChatService.java : l'interface RMI qui définit les actions possibles à distance (envoyer un message, notifier la frappe, modifier, supprimer, changer de photo).

• src/rmi/ChatServiceImpl.java : l'implémentation du service qui reçoit les appels réseau et prévient l'interface graphique.

• src/rmi/RMIManager.java : gère le démarrage du registre RMI local et la connexion vers la machine distante.

• src/ui/ConnectionFrame.java : la première fenêtre pour configurer son profil, son port local et l'adresse du correspondant.

• src/ui/ChatFrame.java : la fenêtre principale de discussion.


Comment lancer l'application :


Option 1 : Avec le fichier exécutable (le plus simple) :

Un fichier RMIChat.jar est déjà prêt à la racine du projet. Pour le lancer :


java -jar RMIChat.jar
Utilisez le code avec précaution.


Option 2 : Recompiler depuis le code source :

Sur Windows (PowerShell) :


mkdir out -Force
javac -d out (Get-ChildItem -Recurse -Filter *.java).FullName
jar cfe RMIChat.jar Main -C out .
java -jar RMIChat.jar


Utilisez le code avec précaution.

Comprendre les adresses IP affichées au démarrage :

• Adresse IP locale : c'est l'adresse IP réelle de votre machine sur le réseau. L'application la détecte et la remplit automatiquement au lancement.

• Adresse IP distante : elle est initialisée à 127.0.0.1 par défaut car l'application ne peut pas deviner à l'avance l'adresse de votre correspondant. Il faut donc la remplacer par l'adresse IP locale de l'autre ordinateur (ou laisser 127.0.0.1 pour un test sur le même PC).


Tester sur deux ordinateurs :

1. Connecter les deux PC sur le même réseau Wi-Fi ou local (et vérifier que le pare-feu autorise Java).

2. Lancer RMIChat.jar sur chaque ordinateur. L'adresse IP locale de chaque PC s'affiche automatiquement.

3. Sur chaque machine, entrer son nom d'utilisateur et cliquer sur Démarrer le service RMI (par exemple sur le port 1099).

4. Renseigner l'adresse IP locale et le port de l'autre PC dans le champ Adresse IP distante, puis cliquer sur Établir la connexion P2P.


Tester seul sur un même ordinateur :

Comme le terminal reste occupé tant que la première fenêtre est ouverte, il existe deux méthodes simples pour ouvrir deux instances en même temps :

• Depuis VS Code (recommandé) : ouvrir Main.java et cliquer une première fois sur le bouton Run au-dessus de main, puis cliquer une seconde fois sur Run pour ouvrir la deuxième fenêtre.

• Depuis le terminal : ouvrir deux onglets de terminal différents (+ dans VS Code) et exécuter java -jar RMIChat.jar dans chacun d'eux.

Une fois les deux fenêtres ouvertes, laisser 127.0.0.1 comme adresse distante (ou utiliser l'adresse IP locale détectée) avec deux ports locaux différents (par exemple 1099 pour la première fenêtre et 1100 pour la seconde).