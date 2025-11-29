from __future__ import annotations

import argparse
from dataclasses import dataclass, field
from typing import Dict, List


TAB_ORDER = ["overview", "budget", "armies", "diplomacy"]


@dataclass
class BranchArmy:
    name: str
    readiness: int
    units: List[str] = field(default_factory=list)
    budget: int = 0

    def describe(self) -> str:
        roster = ", ".join(self.units) if self.units else "aucune unité déclarée"
        return f"{self.name.title()} - Readiness: {self.readiness}% - Budget: {self.budget}M - Units: {roster}"


@dataclass
class Country:
    name: str
    treasury: int
    income: int
    base_expenses: int
    armies: Dict[str, BranchArmy]
    neighbors: List[str]
    diplomacy: Dict[str, str]

    def monthly_delta(self) -> int:
        expenses = self.base_expenses + sum(branch.budget for branch in self.armies.values())
        return self.income - expenses

    def apply_month(self) -> None:
        delta = self.monthly_delta()
        self.treasury += delta
        for army in self.armies.values():
            # Readiness drifts based on budget effort
            army.readiness = max(20, min(100, army.readiness + (army.budget // 50) - 1))

    def set_budget(self, branch: str, amount: int) -> str:
        if branch not in self.armies:
            raise ValueError(f"Branche inconnue: {branch}")
        if amount < 0:
            raise ValueError("Le budget ne peut pas être négatif")
        self.armies[branch].budget = amount
        return f"Budget de {self.name} pour {branch} fixé à {amount}M"

    def set_posture(self, other: str, posture: str) -> str:
        if other not in self.neighbors:
            raise ValueError(f"{other} n'est pas un voisin direct de {self.name}")
        if posture not in {"amicable", "neutral", "hostile"}:
            raise ValueError("Posture invalide: choisir amicable, neutral ou hostile")
        self.diplomacy[other] = posture
        return f"Posture de {self.name} envers {other} => {posture}"


class Game:
    def __init__(self) -> None:
        self.countries = seed_world()
        self.active = self.countries["Gallia"]
        self.tab = "overview"
        self.running = True

    def loop(self, scripted_commands: List[str] | None = None) -> None:
        commands = scripted_commands or []
        print("Bienvenue dans le prototype de jeu de stratégie. Tapez 'help' pour l'aide.")
        while self.running:
            prompt = f"[{self.tab}]> "
            if commands:
                raw = commands.pop(0)
                print(f"{prompt}{raw}")
            else:
                raw = input(prompt)
            self.handle_command(raw.strip())

    def handle_command(self, raw: str) -> None:
        if not raw:
            return
        parts = raw.split()
        command, *args = parts
        try:
            if command == "help":
                self.print_help()
            elif command == "tab":
                self.change_tab(args)
            elif command == "status":
                self.show_status()
            elif command == "allocate":
                self.allocate_budget(args)
            elif command == "posture":
                self.set_posture(args)
            elif command == "end":
                self.end_turn()
            elif command == "quit":
                self.running = False
            else:
                print(f"Commande inconnue: {command}. Tapez 'help'.")
        except ValueError as exc:
            print(f"Erreur: {exc}")

    def print_help(self) -> None:
        print(
            "Commandes disponibles:\n"
            "  help                         Afficher cette aide\n"
            "  tab <overview|budget|armies|diplomacy>   Changer d'onglet\n"
            "  status                       Résumé de la nation active\n"
            "  allocate <pays> <branche> <montant>   Ajuster budget (M)\n"
            "  posture <pays> <posture>    Fixer posture (amicable, neutral, hostile)\n"
            "  end                          Terminer le mois\n"
            "  quit                         Quitter"
        )

    def change_tab(self, args: List[str]) -> None:
        if not args:
            raise ValueError("Précisez l'onglet cible")
        target = args[0]
        if target not in TAB_ORDER:
            raise ValueError(f"Onglet inconnu: {target}")
        self.tab = target
        print(f"Onglet actif => {self.tab}")

    def show_status(self) -> None:
        country = self.active
        print(f"=== {country.name} ===")
        print(f"Trésorerie: {country.treasury}M | Revenus: {country.income}M | Dépenses fixes: {country.base_expenses}M")
        print(f"Delta mensuel: {country.monthly_delta()}M")
        print("-- Armées --")
        for army in country.armies.values():
            print("  " + army.describe())
        print("-- Diplomatie --")
        for neighbor in country.neighbors:
            stance = country.diplomacy.get(neighbor, "neutral")
            print(f"  {neighbor}: {stance}")

    def allocate_budget(self, args: List[str]) -> None:
        if len(args) != 3:
            raise ValueError("Usage: allocate <pays> <branche> <montant>")
        country_name, branch, amount_str = args
        amount = int(amount_str)
        country = self.countries.get(country_name)
        if not country:
            raise ValueError(f"Pays inconnu: {country_name}")
        print(country.set_budget(branch, amount))

    def set_posture(self, args: List[str]) -> None:
        if len(args) != 2:
            raise ValueError("Usage: posture <pays> <posture>")
        other, posture = args
        print(self.active.set_posture(other, posture))

    def end_turn(self) -> None:
        for country in self.countries.values():
            country.apply_month()
        print("Un mois s'est écoulé. Consultez 'status' pour voir l'impact.")


def seed_world() -> Dict[str, Country]:
    gallia = Country(
        name="Gallia",
        treasury=1200,
        income=480,
        base_expenses=180,
        armies={
            "army": BranchArmy("army", readiness=72, budget=120, units=["2e Division", "7e Brigade Mécanisée"]),
            "air": BranchArmy("air", readiness=65, budget=90, units=["Escadron Mirage", "Drone Orion"]),
            "navy": BranchArmy("navy", readiness=58, budget=60, units=["Fregate Aegir", "Sous-marin Classe Saphir"]),
        },
        neighbors=["Alpina", "Baltoria"],
        diplomacy={"Alpina": "amicable", "Baltoria": "neutral"},
    )

    alpina = Country(
        name="Alpina",
        treasury=800,
        income=260,
        base_expenses=120,
        armies={
            "army": BranchArmy("army", readiness=68, budget=80, units=["Brigade Alpine", "Garde Frontalière"]),
            "air": BranchArmy("air", readiness=50, budget=45, units=["Escadrille Defender"]),
            "navy": BranchArmy("navy", readiness=40, budget=25, units=["Patrouilleur Léger"]),
        },
        neighbors=["Gallia"],
        diplomacy={"Gallia": "amicable"},
    )

    baltoria = Country(
        name="Baltoria",
        treasury=950,
        income=300,
        base_expenses=140,
        armies={
            "army": BranchArmy("army", readiness=62, budget=90, units=["Division Nord", "Brigade Blindée"]),
            "air": BranchArmy("air", readiness=55, budget=55, units=["Wing Vitesse"]),
            "navy": BranchArmy("navy", readiness=52, budget=45, units=["Corvette Meris"]),
        },
        neighbors=["Gallia"],
        diplomacy={"Gallia": "neutral"},
    )

    return {c.name: c for c in [gallia, alpina, baltoria]}


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Prototype de jeu de stratégie militaire")
    parser.add_argument(
        "--script",
        help="Suite de commandes séparées par ';' à exécuter automatiquement",
        type=str,
    )
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    commands = args.script.split(";") if args.script else None
    game = Game()
    game.loop(commands)


if __name__ == "__main__":
    main()
