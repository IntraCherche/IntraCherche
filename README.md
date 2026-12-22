# IntraCherche

**Retrouvez n'importe quel document, sans qu'aucune donnée ne quitte votre organisation.**

> *In English: IntraCherche is a self-hosted, offline document search engine for SMB file shares
> (Windows or Samba) with Active Directory (Microsoft or Samba AD), designed for French-speaking
> organisations. No Windows Server is required, so it fits into a Linux-only environment.
> Documentation is in French, except for the security policy, the contribution guide and the
> [English overview](README.en.md) with its [architecture notes](doc/ARCHITECTURE.md).*

IntraCherche est un moteur de recherche documentaire qui fonctionne sur votre propre serveur, sans
connexion à Internet. Il indexe vos partages de fichiers SMB (Windows ou Samba), pages scannées comprises, et
ne montre à chaque utilisateur que les documents auxquels ses droits Active Directory lui donnent
accès. Un assistant bibliothécaire, Sherlock, répond en français aux questions à partir des
documents eux-mêmes et cite les passages sur lesquels il s'appuie. Rien n'est envoyé à un service
extérieur, pas même pour l'intelligence artificielle.

Logiciel libre sous licence EUPL 1.2 : pas de clé de licence, pas de limite d'utilisateurs, pas de
date d'expiration.

[Installation](doc/INSTALL.md) · [Installation sur site et assistance](doc/OFFRE.md) ·
[intracherche.eu](https://intracherche.eu) · [démonstration en ligne](https://try.intracherche.eu)

## Ce que fait IntraCherche

- **Rechercher** dans les fichiers PDF, Word, Excel, PowerPoint, OpenDocument, les courriels et les
  fichiers texte ; les pages scannées sont lues par reconnaissance de caractères (OCR) et se
  retrouvent comme les autres. La recherche par le sens est prise en charge.
- **Respecter les droits** : les droits d'accès de l'annuaire (Active Directory, LDAPS) et de chaque
  fichier décident de ce qui apparaît dans les résultats. Un document qu'un utilisateur n'a pas le
  droit de lire ne lui est jamais montré.
- **Sherlock** : posez une question en français et recevez une réponse rédigée, avec des citations
  vérifiées. Il fonctionne sur votre serveur grâce à Ollama ; avec une carte graphique, les réponses
  arrivent en quelques secondes.
- **Fonctionner hors ligne** : aucun service en nuage, aucune télémétrie, aucun appel vers
  l'extérieur. Les mises à jour arrivent sous forme d'une archive que votre administrateur vérifie,
  jamais automatiquement.

## Historique

IntraCherche n'est pas un projet récent : seul son code public l'est.

- **Juillet 2012** : première ligne de code.
- **2015** : première mise en service dans une grande organisation publique française. Le logiciel
  est aujourd'hui utilisé dans deux grandes organisations publiques françaises.
- **2026** : la version 3, réécrite avec l'aide de modèles d'IA, d'abord locaux puis de pointe, et
  dotée de Sherlock, un assistant qui fonctionne en local.
- **Novembre 2026** : le code est ouvert sous licence EUPL 1.2. Il était propriétaire jusque-là.

L'historique Git public commence à l'ouverture du code : les années précédentes n'y figurent pas.

## Sources : partages SMB uniquement

La seule source prise en charge aujourd'hui est le **partage réseau SMB** (`mountType: SMB`), lu
avec un compte de service. Les répertoires locaux et les autres protocoles ne sont pas pris en
charge en production. L'authentification se fait auprès d'Active Directory en LDAPS.

## Avec ou sans Windows Server

IntraCherche fonctionne avec un Active Directory Microsoft comme avec un **Samba AD** sous Linux, et
lit aussi bien les partages d'un serveur Windows que ceux d'un serveur **Samba**. Aucun serveur
Windows n'est nécessaire : IntraCherche s'intègre dans un environnement entièrement Linux. La
[démonstration en ligne](https://try.intracherche.eu) fonctionne avec Samba, sans aucun serveur
Windows.

Les droits appliqués sont des ACL de type Windows : un serveur de fichiers Samba doit les enregistrer
(`vfs objects = acl_xattr`). Un annuaire OpenLDAP ou FreeIPA seul ne convient pas.

## Installer

Les installations en production visent **Debian 13** (x86-64) et se font à partir d'une archive
prête à installer, sans accès à Internet sur le serveur. Voir le
[guide d'installation](doc/INSTALL.md) et les
[exemples de dimensionnement](doc/Configuration_de_reference.md). L'installation des archives, leur
mise à jour et la réponse à vos questions font l'objet de l'[offre payante](doc/OFFRE.md) ; le
logiciel lui-même est libre.

### Où télécharger une version prête à installer ?

IntraCherche est publié sous forme de code source : aucune archive prête à installer n'est proposée
au téléchargement sur GitHub. Deux possibilités :

- **la construire vous-même**, gratuitement (voir ci-dessous), puis suivre le
  [guide d'installation](doc/INSTALL.md) ;
- **souscrire à l'[assistance technique](doc/OFFRE.md)** pour recevoir des versions prêtes à
  installer et signées numériquement.

### Construire les archives d'installation

Sur une machine Linux x86-64 connectée à Internet, avec les outils suivants :

- JDK 21 et Maven ;
- Node.js (20.19 ou plus récent dans la série 20, ou 22.12 et suivantes) et npm ;
- Python 3.11 ou plus récent, avec `pip` ;
- [uv](https://docs.astral.sh/uv/) ;
- [Ollama](https://ollama.com), pour télécharger le modèle de langage de Sherlock ;
- pandoc et LibreOffice, pour produire le guide d'installation en ODT et PDF ;
- `curl`, `tar`, `zstd` et `sha256sum`.

```bash
./distribution/build-distrib.sh
```

Le script écrit dans `dist/` l'archive de l'application et celle du modèle de langage (plusieurs
gigaoctets chacune), avec leurs fichiers `.sha256`. L'option `--no-model` ne construit que la
première, sans besoin d'Ollama : elle suffit pour une mise à jour si le modèle n'a pas changé.

## Configuration

- `src/main/resources/config/application.yaml` et `indexes.yaml` sont les modèles livrés.
  L'installateur les copie dans `/etc/intracherche/`, où se trouvent les valeurs propres au site.
  L'onglet Configuration du panneau d'administration permet de les modifier.
- `indexes.yaml` déclare les index (un cœur Solr chacun), qui les voit (`visibleToGroups`) et quels
  partages SMB les alimentent. Les droits de chaque fichier s'appliquent toujours à l'intérieur d'un
  index visible.

```yaml
indexes:
  - coreName: HR_Documents
    visibleToGroups: [HR]            # groupes AD (sAMAccountName), ou ALL
    ocr: true
    indexedDirs:
      - mountType: SMB
        smbServer: hr-server
        smbShare: HR_Docs
        smbUser: cs_indexer          # compte de service qui lit le partage
        smbPassword: secret
```

La liste complète des champs est documentée dans les commentaires d'`indexes.yaml` et dans
[`doc/INSTALL.md`](doc/INSTALL.md). Après une modification, redémarrez le service :
`sudo systemctl restart intracherche`.

## Développer

Cette section s'adresse à ceux qui modifient le code. Pour installer IntraCherche, le
[script de construction des archives](#construire-les-archives-dinstallation) suffit : il compile
tout.

### Compiler et tester

L'interface d'abord : Vite l'écrit dans `src/main/resources/static/`, qui n'est pas versionné, et le
JAR la sert depuis ce dossier. Java 21, Maven et Node sont nécessaires.

```bash
(cd src/ui-vue && npm ci && npm run build)
mvn clean install
```

Les tests se lancent avec `mvn test`. Ceux qui ont besoin d'un Solr de démonstration ou d'un serveur
Ollama sont ignorés s'il n'est pas joignable ; `-Dsherlock.ollamaUrl=http://hôte:11434` désigne
l'Ollama à utiliser pour les tests du modèle de langage.

### Lancer sur un poste de développement

L'application a besoin d'un Solr, des services Python (plongements, reclassement, OCR,
reconnaissance d'entités) et d'Ollama : le plus simple pour la faire tourner est d'utiliser
l'archive d'installation ci-dessus. Pour lancer l'application Java depuis les sources, placez vos
réglages dans `config/application-local.yaml` et `config/indexes-test.yaml` à la racine du dépôt
(tous deux ignorés par git : ils contiennent des identifiants), puis :

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Les journaux vont dans un emplacement fixe, `/var/log/intracherche`, sur toutes les machines.
Créez-le une fois :

```bash
sudo install -d -o $USER -g $USER -m 755 /var/log/intracherche
```

## Contribuer et licence

Voir [`CONTRIBUTING.md`](CONTRIBUTING.md). IntraCherche est distribué sous la licence publique de
l'Union européenne v. 1.2 (EUPL-1.2) ; voir [`LICENSE`](LICENSE) et [`NOTICE`](NOTICE).
