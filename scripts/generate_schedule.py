#!/usr/bin/env python3
import argparse
import csv
import io
import json
import unicodedata
import zipfile
from collections import defaultdict
from datetime import datetime, time, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

ROUTE_ID = "IDFM:C01727"
CHERON_STOP_ID = "IDFM:monomodalStopPlace:47952"
PARIS = ZoneInfo("Europe/Paris")
WEEKDAYS = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"]


def read_csv(archive, name):
    with archive.open(name) as file:
        yield from csv.DictReader(io.TextIOWrapper(file, encoding="utf-8-sig"))


def normalize(value):
    decomposed = unicodedata.normalize("NFD", value)
    return "".join(char for char in decomposed if not unicodedata.combining(char)).lower()


def load_trips(archive):
    return {
        row["trip_id"]: row
        for row in read_csv(archive, "trips.txt")
        if row["route_id"] == ROUTE_ID
    }


def load_stop_names(archive):
    return {
        row["stop_id"]: row["stop_name"]
        for row in read_csv(archive, "stops.txt")
    }


def load_active_dates(archive):
    active = defaultdict(set)
    for row in read_csv(archive, "calendar.txt"):
        start = datetime.strptime(row["start_date"], "%Y%m%d").date()
        end = datetime.strptime(row["end_date"], "%Y%m%d").date()
        for offset in range((end - start).days + 1):
            date = start + timedelta(days=offset)
            if row[WEEKDAYS[date.weekday()]] == "1":
                active[row["service_id"]].add(date)
    for row in read_csv(archive, "calendar_dates.txt"):
        date = datetime.strptime(row["date"], "%Y%m%d").date()
        if row["exception_type"] == "1":
            active[row["service_id"]].add(date)
        elif row["exception_type"] == "2":
            active[row["service_id"]].discard(date)
    return active


def collect_cheron(archive, trip_ids):
    cheron = []
    last_stop = {}
    max_sequence = {}
    for row in read_csv(archive, "stop_times.txt"):
        trip_id = row["trip_id"]
        if trip_id not in trip_ids:
            continue
        sequence = int(row["stop_sequence"])
        if sequence > max_sequence.get(trip_id, -1):
            max_sequence[trip_id] = sequence
            last_stop[trip_id] = row["stop_id"]
        if row["stop_id"] == CHERON_STOP_ID and row["departure_time"]:
            cheron.append((trip_id, row["departure_time"]))
    return cheron, last_stop


def gtfs_datetime(service_date, value):
    hours, minutes, seconds = (int(part) for part in value.split(":"))
    naive = datetime.combine(service_date, time()) + timedelta(
        hours=hours,
        minutes=minutes,
        seconds=seconds,
    )
    return naive.replace(tzinfo=PARIS)


def generate(archive_path, output_path):
    now = datetime.now(PARIS)
    end = now + timedelta(days=30)
    with zipfile.ZipFile(archive_path) as archive:
        trips = load_trips(archive)
        cheron, last_stop = collect_cheron(archive, set(trips))
        stop_names = load_stop_names(archive)
        active_dates = load_active_dates(archive)
        departures = set()
        for trip_id, departure_time in cheron:
            trip = trips[trip_id]
            destination = stop_names.get(last_stop.get(trip_id, ""), "")
            if not destination or "dourdan" in normalize(destination):
                continue
            for service_date in active_dates.get(trip["service_id"], set()):
                departure = gtfs_datetime(service_date, departure_time)
                if now <= departure <= end:
                    departures.add((int(departure.timestamp() * 1000), destination))

    payload = {
        "station": "Saint-Chéron",
        "line": "RER C",
        "direction": "Paris / Invalides",
        "source": "Données publiques GTFS Île-de-France Mobilités",
        "generatedAt": now.isoformat(),
        "departures": [
            {"timeEpochMillis": epoch, "destination": destination}
            for epoch, destination in sorted(departures)
        ],
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"{len(departures)} départs générés dans {output_path}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("gtfs_zip", type=Path)
    parser.add_argument("output_json", type=Path)
    args = parser.parse_args()
    generate(args.gtfs_zip, args.output_json)


if __name__ == "__main__":
    main()
