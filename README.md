# Mini jeu de stratégie militaire (prototype)

Ce prototype en Python propose une boucle de jeu textuelle inspirée d'un jeu de stratégie moderne : gestion de budget, armées par branche et diplomatie simplifiée sur une carte fictive.

## Fonctionnalités
- **Vue par onglets** (texte) : `overview`, `budget`, `armies`, `diplomacy` pour naviguer entre les informations principales.
- **Pays jouable** : la nation active (Gallia) dispose d'un budget, d'une trésorerie et de trois branches militaires.
- **Gestion des armées** : ajustez l'effort budgétaire par branche et consultez la readiness et la composition de chaque armée.
- **Diplomatie basique** : modifiez la posture (amicable, neutral, hostile) vis-à-vis des voisins.
- **Tour par tour** : chaque commande `end` applique un mois de dépenses et de revenus.
- **Scriptage** : l'option `--script` permet d'enchaîner des commandes sans interaction (utile pour des démonstrations ou tests rapides).

## Installation
Prérequis : Python 3.9+.

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install --upgrade pip
```

Aucune dépendance externe n'est nécessaire.

## Utilisation
Lancez le jeu interactif :

```bash
python game.py
```

Exemple de scénario automatisé :

```bash
python game.py --script "status;tab budget;allocate Gallia air 80;posture Alpina neutral;end;status;quit"
```

Principales commandes :
- `help` : afficher l'aide.
- `tab <overview|budget|armies|diplomacy>` : changer d'onglet.
- `status` : résumé de la nation active.
- `allocate <country> <branch> <amount>` : ajuster l'effort budgétaire (millions).
- `posture <country> <stance>` : changer la posture diplomatique (amicable, neutral, hostile).
- `end` : terminer le mois et appliquer revenus/dépenses.
- `quit` : quitter la partie.

## Licence
Prototype fourni tel quel pour démonstration.
