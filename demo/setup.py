"""Generate independent credentials for the local Compose demo."""
from pathlib import Path
import secrets

path = Path(__file__).resolve().parents[1] / ".env"
try:
    with path.open("x", encoding="utf-8") as config:
        for key in ("POSTGRES_PASSWORD", "REPORT_PASSWORD"):
            config.write(f"{key}={secrets.token_urlsafe(32)}\n")
    print("Created .env with local database credentials.")
except FileExistsError:
    print("Using the existing .env file.")
