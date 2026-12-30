import importlib.util
import sys
import tempfile
import unittest
from datetime import datetime, timezone
from pathlib import Path

from bson import Decimal128, ObjectId

SCRIPT_PATH = Path(__file__).resolve().parents[1] / "migrate_mongo_to_postgres.py"
SPEC = importlib.util.spec_from_file_location("migrate_mongo_to_postgres", SCRIPT_PATH)
assert SPEC is not None and SPEC.loader is not None
migration = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = migration
SPEC.loader.exec_module(migration)


class ConfigTests(unittest.TestCase):
    def test_load_config_reads_env_file_and_process_env_wins(self):
        with tempfile.TemporaryDirectory() as tmp:
            env_file = Path(tmp) / ".env"
            env_file.write_text(
                "MONGODB_URI=mongodb://file\n"
                "MONGODB_DATABASE='file_db'\n"
                "DB_URL=jdbc:postgresql://localhost:5432/test\n"
                "DB_USER=user\n"
                "DB_PASSWORD='pa#ss'\n",
                encoding="utf-8",
            )

            config = migration.load_config(
                env_file,
                {"MONGODB_URI": "mongodb://process", "DB_USER": "process-user"},
            )

        self.assertEqual("mongodb://process", config["MONGODB_URI"])
        self.assertEqual("process-user", config["DB_USER"])
        self.assertEqual("file_db", config["MONGODB_DATABASE"])
        self.assertEqual("jdbc:postgresql://localhost:5432/test", config["DB_URL"])
        self.assertEqual("pa#ss", config["DB_PASSWORD"])

    def test_normalize_postgres_url_accepts_jdbc_and_postgres_schemes(self):
        self.assertEqual(
            "postgresql://localhost:5432/test",
            migration.normalize_postgres_url("jdbc:postgresql://localhost:5432/test"),
        )
        self.assertEqual(
            "postgresql://localhost:5432/test",
            migration.normalize_postgres_url("postgres://localhost:5432/test"),
        )
        self.assertEqual(
            "postgresql://localhost:5432/test",
            migration.normalize_postgres_url("postgresql://localhost:5432/test"),
        )
        with self.assertRaises(migration.MigrationError):
            migration.normalize_postgres_url("mysql://localhost:3306/test")


class TransformTests(unittest.TestCase):
    def card_document(self, doc_id="card-1"):
        return {
            "_id": doc_id,
            "_class": "com.karate.api.model.Card",
            "name": "Tsuki",
            "type": "WAZA",
            "description": "Golpe directo",
            "value": 2,
            "beltLevel": "WHITE",
        }

    def test_card_string_id_preserved_and_defaults_applied(self):
        transformed = migration.transform_document("cards", self.card_document())

        self.assertEqual("card-1", transformed.id)
        self.assertEqual("Tsuki", transformed.data["name"])
        self.assertEqual([], transformed.data["connections"])
        self.assertTrue(transformed.data["isActive"])
        self.assertNotIn("_class", transformed.data)

    def test_card_object_id_converted_to_hex_string(self):
        object_id = ObjectId()
        raw = self.card_document(object_id)
        raw["_class"] = "com.karate.api.model.Card"

        transformed = migration.transform_document("cards", raw)

        self.assertEqual(str(object_id), transformed.id)
        self.assertNotIn("_class", transformed.data)

    def test_player_defaults_are_filled(self):
        transformed = migration.transform_document(
            "players",
            {"_id": "player-1", "username": "alice", "email": "alice@example.com"},
        )

        self.assertEqual("player-1", transformed.id)
        self.assertIsNone(transformed.data["password"])
        self.assertEqual(20, transformed.data["resistance"])
        self.assertEqual("WHITE", transformed.data["currentBelt"])
        self.assertEqual([], transformed.data["completedKatas"])
        self.assertEqual(
            {
                "gamesPlayed": 0,
                "gamesWon": 0,
                "ipponsScored": 0,
                "perfectKatas": 0,
            },
            transformed.data["stats"],
        )
        self.assertTrue(transformed.data["isActive"])

    def test_game_nested_state_dates_and_nested_class_are_normalized(self):
        raw = {
            "_id": "game-1",
            "_class": "com.karate.api.model.Game",
            "player1Id": "player-1",
            "player2Id": "player-2",
            "status": "IN_PROGRESS",
            "createdAt": datetime(2026, 1, 2, 3, 4, 5, 123000, tzinfo=timezone.utc),
            "updatedAt": datetime(2026, 1, 2, 3, 5, 0),
            "deck": [
                {"id": "deck-1", "kind": "WAZA", "waza": "TSUKI", "_class": "Nested"},
                {"id": "deck-2", "kind": "KATA", "kataId": "heian-shodan"},
            ],
            "player1State": {
                "playerId": "player-1",
                "name": "Alice",
                "hp": 17,
                "hand": [{"id": "hand-1", "kind": "REI"}],
                "completedLevels": ["level-1"],
                "completedKatas": ["Heian Shodan"],
                "revealedToOpponent": True,
            },
            "phase": "ACTION",
            "log": [{"message": "Game started", "kind": "system"}],
            "turnNumber": 2,
        }

        transformed = migration.transform_document("games", raw)

        self.assertEqual("game-1", transformed.id)
        self.assertEqual("2026-01-02T03:04:05.123000", transformed.data["createdAt"])
        self.assertEqual("2026-01-02T03:05:00", transformed.data["updatedAt"])
        self.assertIsNone(transformed.data["completedAt"])
        self.assertEqual(20, transformed.data["player1Resistance"])
        self.assertEqual(20, transformed.data["player2Resistance"])
        self.assertEqual(2, len(transformed.data["deck"]))
        self.assertNotIn("_class", transformed.data["deck"][0])
        self.assertEqual("TSUKI", transformed.data["deck"][0]["waza"])
        self.assertEqual(17, transformed.data["player1State"]["hp"])
        self.assertEqual(["level-1"], transformed.data["player1State"]["completedLevels"])
        self.assertTrue(transformed.data["player1State"]["revealedToOpponent"])
        self.assertIsNone(transformed.data["player2State"])
        self.assertEqual("ACTION", transformed.data["phase"])
        self.assertEqual("Game started", transformed.data["log"][0]["message"])
        self.assertEqual(2, transformed.data["turnNumber"])

    def test_invalid_documents_fail_validation(self):
        with self.assertRaises(migration.MigrationError):
            migration.transform_document(
                "cards",
                {"name": "No id", "type": "WAZA", "description": "x", "value": 1, "beltLevel": "WHITE"},
            )

        invalid_type = self.card_document()
        invalid_type["type"] = "UNKNOWN"
        with self.assertRaises(migration.MigrationError):
            migration.transform_document("cards", invalid_type)

        invalid_card = self.card_document()
        invalid_card["name"] = ""
        with self.assertRaises(migration.MigrationError):
            migration.transform_document("cards", invalid_card)

        invalid_game = {
            "_id": "game-2",
            "player1Id": "player-1",
            "deck": [{"id": "deck-1", "kind": "UNKNOWN"}],
        }
        with self.assertRaises(migration.MigrationError):
            migration.transform_document("games", invalid_game)

        unsupported = self.card_document()
        unsupported["description"] = Decimal128("1.5")
        with self.assertRaises(migration.MigrationError):
            migration.transform_document("cards", unsupported)


if __name__ == "__main__":
    unittest.main()
