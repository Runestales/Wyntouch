# WynTouch (mod client Fabric 26.4)

La touche d'inventaire lance `/inventaire` (écran Atelier) sur les serveurs qui l'annoncent.

- Le serveur (plugin Atelier) envoie `wyntouch:hello` avec la commande (`wyntouch.command` de config.yml d'Atelier)
  quand le client enregistre ce canal. Sans ce message (autres serveurs) : inventaire vanilla.
- Touches réglables (Options > Commandes > WynTouch) : Coffre de l'Ender (H) et Sac (J) ; commandes annoncées par
  Atelier (`wyntouch.shortcuts` : `enderchest`, `sac`), lignes `id=commande` après la 1re ligne de l'annonce.
- Accroupi, en créatif ou sur une monture avec inventaire : inventaire vanilla.
- Mixin : `Minecraft#handleKeybinds` (HEAD), consomme les appuis de `keyInventory` et envoie la commande.
- Dépendances client : Fabric Loader ≥ 0.20.1, Fabric API.
- Compilation avec le JDK 25 et Gradle 9.8.2. Lancez `gradle build` à la racine du dépôt pour produire `build/libs/WynTouch-beta.jar`.
- Liste des joueurs (Tab) aux couleurs des écrans Atelier (`WynTab`, mixin `PlayerTabOverlay#extractContents`) sur les
  serveurs WynTouch ; coupée si l'annonce contient `tab=false` (`wyntouch.tab` d'Atelier).
- Réglages du joueur : `config/wyntouch.json` (créé au premier lancement, relu à chaud) : `tabOpacity` (0.0-1.0, fonds du
  Tab) et `tabMaxScale` (1.0-3.0 ; le Tab prend la plus grande échelle ≤ ce maximum qui tient à l'écran, `WynTab.draw`).
- Maj / Ctrl : l'état est envoyé au serveur (`KeysPayload`, canal `wyntouch:keys`) à chaque changement, pour le Maj + clic des écrans Atelier.
- Clic molette sur un bloc hors de portée (annonce `remote=<portée>`) : demande d'ouverture à distance (`RemotePayload`, mixin `pickBlockOrEntity`).


## Tableau des quêtes principales (1.8.0)

Le serveur (Atelier + zQuests) envoie les étapes des quêtes principales : étape(s) déjà faite(s), étape en cours avec sa
barre de progression, puis les étapes à venir (pour savoir à l'avance ce qui sera demandé). Une touche réglable
(Options > Commandes > WynTouch > « Tableau des quêtes », **K** par défaut) l'affiche ou le masque.

Réglages dans `config/wyntouch.json` (relu à chaud, valeurs ajoutées automatiquement) :

| Clé | Rôle |
|---|---|
| `questOpacity` | opacité des fonds (0.0 à 1.0) |
| `questScale` | taille (0.5 à 3.0) |
| `questWidth` | largeur en pixels (100 à 300) |
| `questSide` | `left` ou `right` |
| `questOffsetX` / `questOffsetY` | marge au bord / décalage depuis le milieu de l'écran |
| `questDetails` | 0 noms seuls, 1 description de l'étape en cours, 2 toutes les descriptions |
| `questsVisible` | affiché ou masqué (mis à jour par la touche) |

## Ouverture à distance des machines

Le clic molette sur une machine du plugin Machines (meuble Nexo, épouvantail…) hors de portée ouvre son menu : si aucun
bloc n'est à portée, le mod demande au serveur ce qui est visé (bloc, meuble ou machine).

## Stats du joueur dans /inventaire

Sur le panneau d'armure, le mod affiche la vie réelle et les stats envoyées par le serveur (niveau, attaque, défense,
réduction, agilité, vitesse). Le serveur les place dans le texte de description de l'objet de la case 6 du conteneur : première
ligne = armure, ligne « Vie x / y » (points de vie réels, le client ne voit que la vie ramenée à 20), puis une ligne par stat.
Sans cet objet (autre serveur), le mod garde la vie du client et n'affiche que l'armure.

## Quêtes de métiers et stats du profil à l'écran

Le serveur ajoute deux choses au texte des quêtes (canal `wyntouch:quests`) :

- un tableau `board metiers` : les quêtes de niveau ou de prestige des métiers du joueur, avec leur progression. Il s'affiche
  avec les autres tableaux de quêtes (même réglages, empilé du même côté) ;
- des lignes `stat nom valeur` : le module « Stats du profil » (niveau, vie, attaque, défense, agilité, vitesse). Il se place
  par défaut sous le compteur FPS ; `/modmenueditor` permet de le déplacer ou de le masquer.

Un serveur qui n'envoie rien de tout cela n'affiche rien de plus.
