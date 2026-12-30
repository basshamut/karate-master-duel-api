#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import os
import sys
from collections import Counter
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Mapping, Sequence

from bson import ObjectId

COLLECTIONS = ("cards", "players", "games")
CARD_TYPES = {"WAZA", "REI", "KATA", "FLUIDEZ", "CONTROL"}
BELT_LEVELS = {"WHITE", "YELLOW", "ORANGE", "GREEN", "BLUE", "BROWN", "BLACK"}
GAME_STATUSES = {"WAITING", "IN_PROGRESS", "COMPLETED", "CANCELLED"}
VICTORY_TYPES = {"DESGASTE", "IPPON"}
GAME_PHASES = {"DRAW", "ACTION", "DISCARD"}
CARD_KINDS = {"WAZA", "REI", "KATA", "COMODIN", "ESPECIAL"}
WAZA_TYPES = {"TSUKI", "GERI", "UKE"}
ENV_KEYS = ("MONGODB_URI", "MONGODB_DATABASE", "DB_URL", "DB_USER", "DB_PASSWORD")


class MigrationError(Exception):
    pass


@dataclass(frozen=True)
class TransformedDocument:
    collection: str
    id: str
    data: dict[str, Any]


def default_env_file() -> Path:
    return Path(__file__).resolve().parents[2] / ".env"


def parse_env_file(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.exists():
        return values

    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("export "):
            line = line[len("export "):].strip()
        if "=" not in line:
            continue
        key, value = line.split("=", 1)
        key = key.strip()
        value = value.strip()
        if not key:
            continue
        if len(value) >= 2 and value[0] == value[-1] and value[0] in ("'", '"'):
            value = value[1:-1]
        values[key] = value
    return values


def load_config(env_file: Path, environ: Mapping[str, str] | None = None) -> dict[str, str]:
    config = parse_env_file(env_file)
    process_env = os.environ if environ is None else environ
    for key in ENV_KEYS:
        value = process_env.get(key)
        if value is not None and value != "":
            config[key] = value
    return config


def normalize_postgres_url(url: str) -> str:
    normalized = url.strip()
    if normalized.startswith("jdbc:"):
        normalized = normalized[len("jdbc:"):]
    if normalized.startswith("postgres://"):
        normalized = "postgresql://" + normalized[len("postgres://"):]
    if not normalized.startswith("postgresql://"):
        raise MigrationError("DB_URL debe usar el esquema jdbc:postgresql:// o postgresql://")
    return normalized


def _now_iso() -> str:
    return datetime.now(timezone.utc).replace(tzinfo=None).isoformat()


def _normalize_id(value: Any) -> str:
    if isinstance(value, ObjectId):
        return str(value)
    if isinstance(value, str) and value:
        return value
    raise MigrationError(f"_id debe ser una cadena no vacía o ObjectId, recibido {type(value).__name__}")


def normalize_value(value: Any) -> Any:
    if isinstance(value, ObjectId):
        return str(value)
    if isinstance(value, datetime):
        if value.tzinfo is not None:
            value = value.astimezone(timezone.utc).replace(tzinfo=None)
        return value.isoformat()
    if isinstance(value, Mapping):
        return {
            key: normalize_value(item)
            for key, item in value.items()
            if key != "_class"
        }
    if isinstance(value, list):
        return [normalize_value(item) for item in value]
    if isinstance(value, (str, int, float, bool)) or value is None:
        return value
    raise MigrationError(f"Tipo BSON no soportado: {type(value).__name__}")


def _with_default(data: dict[str, Any], key: str, default: Any) -> None:
    if key not in data or data[key] is None:
        data[key] = default


def _require_string(
    data: Mapping[str, Any],
    key: str,
    collection: str,
    doc_id: str,
    *,
    allow_empty: bool = False,
) -> str:
    value = data.get(key)
    if not isinstance(value, str) or (not allow_empty and not value.strip()):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser un texto")
    return value


def _optional_string(data: Mapping[str, Any], key: str, collection: str, doc_id: str) -> None:
    value = data.get(key)
    if value is not None and not isinstance(value, str):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser texto o null")


def _int_field(
    data: Mapping[str, Any],
    key: str,
    default: int | None,
    collection: str,
    doc_id: str,
    *,
    required: bool = False,
) -> int | None:
    if key not in data or data[key] is None:
        if required:
            raise MigrationError(f"{collection}/{doc_id}: falta '{key}'")
        data[key] = default
        return default
    value = data[key]
    if isinstance(value, bool) or not isinstance(value, int):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser entero")
    return value


def _bool_field(data: dict[str, Any], key: str, default: bool, collection: str, doc_id: str) -> None:
    _with_default(data, key, default)
    if not isinstance(data[key], bool):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser booleano")


def _enum_field(
    data: dict[str, Any],
    key: str,
    allowed: set[str],
    default: str | None,
    collection: str,
    doc_id: str,
    *,
    required: bool = False,
) -> None:
    if key not in data or data[key] is None:
        if required:
            raise MigrationError(f"{collection}/{doc_id}: falta '{key}'")
        data[key] = default
        return
    if data[key] not in allowed:
        raise MigrationError(f"{collection}/{doc_id}: valor inválido para '{key}': {data[key]!r}")


def _string_list(
    data: dict[str, Any],
    key: str,
    collection: str,
    doc_id: str,
) -> None:
    _with_default(data, key, [])
    value = data[key]
    if not isinstance(value, list) or any(not isinstance(item, str) for item in value):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser una lista de textos")


def _validate_iso_datetime(data: Mapping[str, Any], key: str, collection: str, doc_id: str) -> None:
    value = data.get(key)
    if not isinstance(value, str):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser una fecha ISO-8601")
    try:
        datetime.fromisoformat(value)
    except ValueError as exc:
        raise MigrationError(f"{collection}/{doc_id}: '{key}' no es una fecha ISO-8601 válida") from exc


def _validate_game_card(value: Any, collection: str, doc_id: str, field: str) -> None:
    if not isinstance(value, dict):
        raise MigrationError(f"{collection}/{doc_id}: '{field}' debe ser un objeto")
    _require_string(value, "id", collection, doc_id)
    _enum_field(value, "kind", CARD_KINDS, None, collection, doc_id, required=True)
    if value.get("waza") is not None and value["waza"] not in WAZA_TYPES:
        raise MigrationError(f"{collection}/{doc_id}: '{field}.waza' inválido")
    _optional_string(value, "sub", collection, doc_id)
    _optional_string(value, "kataId", collection, doc_id)


def _validate_game_card_list(data: dict[str, Any], key: str, collection: str, doc_id: str) -> None:
    _with_default(data, key, [])
    value = data[key]
    if not isinstance(value, list):
        raise MigrationError(f"{collection}/{doc_id}: '{key}' debe ser una lista")
    for index, item in enumerate(value):
        _validate_game_card(item, collection, doc_id, f"{key}[{index}]")


def _validate_player_state(value: Any, collection: str, doc_id: str, field: str) -> None:
    if not isinstance(value, dict):
        raise MigrationError(f"{collection}/{doc_id}: '{field}' debe ser un objeto")
    _require_string(value, "playerId", collection, doc_id)
    _require_string(value, "name", collection, doc_id, allow_empty=True)
    _int_field(value, "hp", 20, collection, doc_id)
    _validate_game_card_list(value, "hand", collection, doc_id)
    _validate_game_card_list(value, "discard", collection, doc_id)
    _string_list(value, "completedLevels", collection, doc_id)
    _string_list(value, "completedKatas", collection, doc_id)
    _bool_field(value, "revealedToOpponent", False, collection, doc_id)


def _validate_card(data: dict[str, Any], doc_id: str) -> dict[str, Any]:
    collection = "cards"
    _require_string(data, "name", collection, doc_id)
    _enum_field(data, "type", CARD_TYPES, None, collection, doc_id, required=True)
    _require_string(data, "description", collection, doc_id, allow_empty=True)
    _int_field(data, "value", None, collection, doc_id, required=True)
    _enum_field(data, "beltLevel", BELT_LEVELS, None, collection, doc_id, required=True)
    _string_list(data, "connections", collection, doc_id)
    _bool_field(data, "isActive", True, collection, doc_id)
    return data


def _validate_player_stats(data: dict[str, Any], collection: str, doc_id: str) -> None:
    _with_default(
        data,
        "stats",
        {"gamesPlayed": 0, "gamesWon": 0, "ipponsScored": 0, "perfectKatas": 0},
    )
    stats = data["stats"]
    if not isinstance(stats, dict):
        raise MigrationError(f"{collection}/{doc_id}: 'stats' debe ser un objeto")
    for key in ("gamesPlayed", "gamesWon", "ipponsScored", "perfectKatas"):
        _int_field(stats, key, 0, collection, doc_id)


def _validate_player(data: dict[str, Any], doc_id: str) -> dict[str, Any]:
    collection = "players"
    _require_string(data, "username", collection, doc_id)
    _require_string(data, "email", collection, doc_id)
    _with_default(data, "password", None)
    _optional_string(data, "password", collection, doc_id)
    _int_field(data, "resistance", 20, collection, doc_id)
    _enum_field(data, "currentBelt", BELT_LEVELS, "WHITE", collection, doc_id)
    _string_list(data, "completedKatas", collection, doc_id)
    _validate_player_stats(data, collection, doc_id)
    _bool_field(data, "isActive", True, collection, doc_id)
    return data


def _validate_game_log(data: dict[str, Any], collection: str, doc_id: str) -> None:
    _with_default(data, "log", [])
    log = data["log"]
    if not isinstance(log, list):
        raise MigrationError(f"{collection}/{doc_id}: 'log' debe ser una lista")
    for index, entry in enumerate(log):
        if not isinstance(entry, dict):
            raise MigrationError(f"{collection}/{doc_id}: 'log[{index}]' debe ser un objeto")
        _require_string(entry, "message", collection, doc_id, allow_empty=True)
        _require_string(entry, "kind", collection, doc_id, allow_empty=True)


def _validate_game(data: dict[str, Any], doc_id: str) -> dict[str, Any]:
    collection = "games"
    _require_string(data, "player1Id", collection, doc_id)
    _with_default(data, "player2Id", None)
    _optional_string(data, "player2Id", collection, doc_id)
    _enum_field(data, "status", GAME_STATUSES, "WAITING", collection, doc_id)
    _with_default(data, "currentPlayerId", None)
    _optional_string(data, "currentPlayerId", collection, doc_id)
    _int_field(data, "player1Resistance", 20, collection, doc_id)
    _int_field(data, "player2Resistance", 20, collection, doc_id)
    _with_default(data, "winnerId", None)
    _optional_string(data, "winnerId", collection, doc_id)
    _enum_field(data, "victoryType", VICTORY_TYPES, None, collection, doc_id)
    _with_default(data, "createdAt", _now_iso())
    _with_default(data, "updatedAt", _now_iso())
    _validate_iso_datetime(data, "createdAt", collection, doc_id)
    _validate_iso_datetime(data, "updatedAt", collection, doc_id)
    _with_default(data, "completedAt", None)
    if data["completedAt"] is not None:
        _validate_iso_datetime(data, "completedAt", collection, doc_id)
    _validate_game_card_list(data, "deck", collection, doc_id)
    for state_field in ("player1State", "player2State"):
        _with_default(data, state_field, None)
        if data[state_field] is not None:
            _validate_player_state(data[state_field], collection, doc_id, state_field)
    _enum_field(data, "phase", GAME_PHASES, "DRAW", collection, doc_id)
    _validate_game_log(data, collection, doc_id)
    _int_field(data, "turnNumber", 0, collection, doc_id)
    return data


def transform_document(collection: str, raw: Mapping[str, Any]) -> TransformedDocument:
    if collection not in COLLECTIONS:
        raise MigrationError(f"Colección no soportada: {collection}")
    if "_id" not in raw:
        raise MigrationError(f"{collection}: documento sin _id")

    doc_id = _normalize_id(raw["_id"])
    data = {
        key: normalize_value(value)
        for key, value in raw.items()
        if key not in ("_id", "_class")
    }

    if collection == "cards":
        data = _validate_card(data, doc_id)
    elif collection == "players":
        data = _validate_player(data, doc_id)
    else:
        data = _validate_game(data, doc_id)

    return TransformedDocument(collection=collection, id=doc_id, data=data)


def transform_collection(collection: str, raw_documents: Sequence[Mapping[str, Any]]) -> list[TransformedDocument]:
    transformed: list[TransformedDocument] = []
    for index, raw in enumerate(raw_documents):
        try:
            transformed.append(transform_document(collection, raw))
        except MigrationError as exc:
            raise MigrationError(f"{collection}[{index}]: {exc}") from exc
    return transformed


def read_mongo_documents(config: Mapping[str, str]) -> dict[str, list[dict[str, Any]]]:
    mongo_uri = config.get("MONGODB_URI")
    mongo_database = config.get("MONGODB_DATABASE")
    if not mongo_uri or not mongo_database:
        raise MigrationError("Faltan MONGODB_URI y MONGODB_DATABASE en la configuración")

    client = None
    try:
        from pymongo import MongoClient

        client = MongoClient(
            mongo_uri,
            serverSelectionTimeoutMS=10000,
            connectTimeoutMS=10000,
        )
        client.admin.command("ping")
        database = client[mongo_database]
        return {
            collection: list(database[collection].find({}))
            for collection in COLLECTIONS
        }
    except MigrationError:
        raise
    except Exception as exc:
        raise MigrationError(f"No se pudo leer MongoDB: {exc}") from exc
    finally:
        if client is not None:
            client.close()


def write_to_postgres(
    config: Mapping[str, str],
    transformed: Sequence[TransformedDocument],
) -> tuple[Counter[str], Counter[str]]:
    db_url = config.get("DB_URL")
    db_user = config.get("DB_USER")
    db_password = config.get("DB_PASSWORD")
    if not db_url or not db_user or not db_password:
        raise MigrationError("Faltan DB_URL, DB_USER y DB_PASSWORD en la configuración")

    postgres_url = normalize_postgres_url(db_url)
    source_counts = Counter(document.collection for document in transformed)
    inserted_counts: Counter[str] = Counter()

    try:
        import psycopg

        with psycopg.connect(postgres_url, user=db_user, password=db_password) as connection:
            with connection.transaction():
                for table in COLLECTIONS:
                    table_exists = connection.execute(
                        "SELECT EXISTS ("
                        "SELECT 1 FROM information_schema.tables "
                        "WHERE table_schema = current_schema() AND table_name = %s"
                        ")",
                        (table,),
                    ).fetchone()[0]
                    if not table_exists:
                        raise MigrationError(
                            f"La tabla '{table}' no existe; ejecuta Flyway antes de migrar"
                        )

                for document in transformed:
                    result = connection.execute(
                        f"INSERT INTO {document.collection} (id, data) VALUES (%s, %s::jsonb) "
                        "ON CONFLICT (id) DO NOTHING",
                        (document.id, json.dumps(document.data, ensure_ascii=False)),
                    )
                    inserted_counts[document.collection] += result.rowcount or 0

                target_counts: Counter[str] = Counter()
                for table in COLLECTIONS:
                    target_counts[table] = connection.execute(
                        f"SELECT COUNT(*) FROM {table}"
                    ).fetchone()[0]

                mismatches = []
                for table in COLLECTIONS:
                    if source_counts[table] != target_counts[table]:
                        mismatches.append(
                            f"{table}: origen={source_counts[table]} destino={target_counts[table]}"
                        )
                if mismatches:
                    raise MigrationError("Reconciliación fallida: " + ", ".join(mismatches))

        return target_counts, inserted_counts
    except MigrationError:
        raise
    except Exception as exc:
        raise MigrationError(f"No se pudo escribir en PostgreSQL: {exc}") from exc


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Migra las colecciones MongoDB de Karate Cards a tablas JSONB en PostgreSQL."
    )
    parser.add_argument(
        "--env-file",
        type=Path,
        default=default_env_file(),
        help="Ruta al archivo .env (por defecto el .env de la raíz del proyecto).",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Valida y transforma los documentos sin escribir en PostgreSQL.",
    )
    args = parser.parse_args(argv)

    try:
        config = load_config(args.env_file)
        raw_documents = read_mongo_documents(config)
        transformed: list[TransformedDocument] = []
        for collection in COLLECTIONS:
            transformed.extend(transform_collection(collection, raw_documents[collection]))

        source_counts = Counter(document.collection for document in transformed)
        if args.dry_run:
            print("Dry run completado: no se escribió en PostgreSQL.")
            for collection in COLLECTIONS:
                print(f"{collection}: {source_counts[collection]}")
            print(f"total: {len(transformed)}")
            return 0

        target_counts, inserted_counts = write_to_postgres(config, transformed)
        print("Migración completada.")
        for collection in COLLECTIONS:
            print(
                f"{collection}: origen={source_counts[collection]} "
                f"insertados={inserted_counts[collection]} destino={target_counts[collection]}"
            )
        return 0
    except MigrationError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
