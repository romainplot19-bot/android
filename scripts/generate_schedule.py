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

RER_C_ROUTE_ID = "IDFM:C01727"
LINE_L_ROUTE_ID = "IDFM:C01740"
ROUTE_IDS = {RER_C_ROUTE_ID, LINE_L_ROUTE_ID}
CHERON_STOP_ID = "IDFM:monomodalStopPlace:47952"
MITTERRAND_STOP_ID = "IDFM:monomodalStopPlace:45301"
SAINT_LAZARE_STOP_ID = "IDFM:monomodalStopPlace:58566"
BECON_STOP_ID = "IDFM:monomodalStopPlace:47923"
PARIS = ZoneInfo("Europe/Paris")
WEEKDAYS = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"]


def read_csv(archive, name):
    with archive.open(name) as file:
        yield from csv.DictReader(io.TextIOWrapper(file, encoding="utf-8-sig"))


def normalize(value):
    decomposed = unicodedata.normalize("NFD", value)
    normalized = "".join(char for char in decomposed if not unicodedata.combining(char)).lower()
    return " ".join(normalized.replace("-", " ").split())


def load_trips(archive):
    return {
        row["trip_id"]: row
        for row in read_csv(archive, "trips.txt")
        if row["route_id"] in ROUTE_IDS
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


def collect_stops(archive, trip_ids, stop_ids):
    rows_by_stop = {stop_id: [] for stop_id in stop_ids}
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
        if row["stop_id"] in stop_ids and row["departure_time"]:
            rows_by_stop[row["stop_id"]].append((trip_id, row["departure_time"], sequence))
    return rows_by_stop, last_stop


def gtfs_datetime(service_date, value):
    hours, minutes, seconds = (int(part) for part in value.split(":"))
    naive = datetime.combine(service_date, time()) + timedelta(
        hours=hours,
        minutes=minutes,
        seconds=seconds,
    )
    return naive.replace(tzinfo=PARIS)


def matches_direction(destination, direction):
    normalized = normalize(destination)
    if direction == "paris":
        return "dourdan" not in normalized
    if direction == "dourdan":
        return "dourdan" in normalized
    return True


def generate_departures(trips, rows, last_stop, stop_names, active_dates, now, end, direction):
    departures = set()
    for trip_id, departure_time, _ in rows:
        trip = trips[trip_id]
        destination = stop_names.get(last_stop.get(trip_id, ""), "")
        if not destination or not matches_direction(destination, direction):
            continue
        for service_date in active_dates.get(trip["service_id"], set()):
            departure = gtfs_datetime(service_date, departure_time)
            if now <= departure <= end:
                departures.add((int(departure.timestamp() * 1000), destination))
    return departures


def generate_line_l_departures(
    trips,
    rows_by_stop,
    active_dates,
    now,
    end,
    origin_stop_id,
    target_stop_id,
    origin_before_target,
    destination_label,
):
    target_sequences = {
        trip_id: sequence
        for trip_id, _, sequence in rows_by_stop[target_stop_id]
    }
    departures = set()
    for trip_id, departure_time, origin_sequence in rows_by_stop[origin_stop_id]:
        target_sequence = target_sequences.get(trip_id)
        if target_sequence is None:
            continue
        if origin_before_target and origin_sequence >= target_sequence:
            continue
        if not origin_before_target and origin_sequence <= target_sequence:
            continue
        for service_date in active_dates.get(trips[trip_id]["service_id"], set()):
            departure = gtfs_datetime(service_date, departure_time)
            if now <= departure <= end:
                departures.add((int(departure.timestamp() * 1000), destination_label))
    return departures


def schedule_payload(station, direction, departures):
    return {
        "station": station,
        "direction": direction,
        "departures": [
            {"timeEpochMillis": epoch, "destination": destination}
            for epoch, destination in sorted(departures)
        ],
    }


def generate(archive_path, output_path):
    now = datetime.now(PARIS)
    end = now + timedelta(days=30)
    with zipfile.ZipFile(archive_path) as archive:
        trips = load_trips(archive)
        rows_by_stop, last_stop = collect_stops(
            archive,
            set(trips),
            {CHERON_STOP_ID, MITTERRAND_STOP_ID, SAINT_LAZARE_STOP_ID, BECON_STOP_ID},
        )
        stop_names = load_stop_names(archive)
        active_dates = load_active_dates(archive)
        rer_c_morning = generate_departures(
            trips,
            rows_by_stop[CHERON_STOP_ID],
            last_stop,
            stop_names,
            active_dates,
            now,
            end,
            "paris",
        )
        rer_c_other = generate_departures(
            trips,
            rows_by_stop[MITTERRAND_STOP_ID],
            last_stop,
            stop_names,
            active_dates,
            now,
            end,
            "dourdan",
        )
        line_l_morning = generate_line_l_departures(
            trips,
            rows_by_stop,
            active_dates,
            now,
            end,
            SAINT_LAZARE_STOP_ID,
            BECON_STOP_ID,
            True,
            "Bécon-les-Bruyères",
        )
        line_l_other = generate_line_l_departures(
            trips,
            rows_by_stop,
            active_dates,
            now,
            end,
            BECON_STOP_ID,
            SAINT_LAZARE_STOP_ID,
            False,
            "Gare Saint-Lazare",
        )

    payload = {
        "source": "Données publiques GTFS Île-de-France Mobilités",
        "generatedAt": now.isoformat(),
        "rerC": {
            "morning": schedule_payload("Saint-Chéron", "Paris / Invalides", rer_c_morning),
            "other": schedule_payload(
                "Bibliothèque François Mitterrand",
                "Dourdan",
                rer_c_other,
            ),
        },
        "lineL": {
            "morning": schedule_payload(
                "Gare Saint-Lazare",
                "Bécon-les-Bruyères",
                line_l_morning,
            ),
            "other": schedule_payload(
                "Gare de Bécon-les-Bruyères",
                "Gare Saint-Lazare",
                line_l_other,
            ),
        },
    }
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )
    print(
        f"RER C : {len(rer_c_morning)} le matin, {len(rer_c_other)} les autres heures. "
        f"Ligne L : {len(line_l_morning)} le matin, {len(line_l_other)} les autres heures. "
        f"Fichier : {output_path}"
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("gtfs_zip", type=Path)
    parser.add_argument("output_json", type=Path)
    args = parser.parse_args()
    generate(args.gtfs_zip, args.output_json)


if __name__ == "__main__":
    main()
