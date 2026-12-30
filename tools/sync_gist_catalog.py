#!/usr/bin/env python3
"""Fetch GTA 6 radio stations from the user's Gist, excluding 'In-Game Extras'."""

import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GIST_ID = "0b245b4e79b9432de4af72e7abecff92"

STATION_META = {
    "AfroBank FM": ("afrobank_fm", 96.3, "Afrobeats e Amapiano", "#22C55E", "#F2B84B"),
    "Back Country Radio": ("back_country", 92.5, "Country Clássico", "#D97736", "#F5E6C8"),
    "CircoLoco Records Radio": ("circoloco", 107.7, "House e Club", "#FF4B3E", "#EAE4D7"),
    "Cocoteo FM": ("cocoteo_fm", 105.9, "Reggaeton e Urbano Latino", "#FF8A2B", "#2DD4BF"),
    "Dirty South Classics": ("dirty_south", 95.7, "Rap Sulista Clássico", "#F2B84B", "#D97736"),
    "Emotion 98.3": ("emotion_98_3", 98.3, "Soft Rock e Baladas", "#FF5F6D", "#F5E6C8"),
    "Flash FM": ("flash_fm", 101.5, "Pop e Dance-Pop", "#FF4B3E", "#FFD166"),
    "Gloriana Blues Radio": ("gloriana_blues", 90.3, "Blues Elétrico", "#0EA5E9", "#F5E6C8"),
    "Honey FM": ("honey_fm", 103.1, "R&B Anos 90 e Soul", "#F2B84B", "#E05A47"),
    "Kaleidoscope FM": ("kaleidoscope_fm", 102.3, "Pop Internacional", "#2DD4BF", "#FF8A2B"),
    "Leonida Jazz Radio": ("leonida_jazz", 88.7, "Jazz-Funk e Fusion", "#3B82F6", "#F2B84B"),
    "Radio La Ola": ("radio_la_ola", 100.7, "Salsa e Merengue", "#06B6D4", "#FF6B4A"),
    "Radio On-U": ("radio_on_u", 99.9, "Dub e Reggae Raiz", "#16A34A", "#EAB308"),
    "Stockyard FM": ("stockyard_fm", 91.9, "Indie e Eletrônica", "#38E8C6", "#D8DEE9"),
    "Symphony FM": ("symphony_fm", 88.1, "Música Clássica", "#D8DEE9", "#B91C1C"),
    "The Chamber 106.6": ("the_chamber", 106.6, "Metal e Thrash", "#DC2626", "#9CA3AF"),
    "The Sniper of La Perle": ("sniper_la_perle", 105.1, "Kompa e Caribe", "#0EA5E9", "#DC2626"),
    "The Vault Radio": ("the_vault", 104.3, "House Underground", "#F97316", "#38E8C6"),
    "V-Rock": ("v_rock", 97.3, "Classic e Hard Rock", "#EF4444", "#F2B84B"),
    "Vice City FM": ("vice_city_fm", 99.1, "Synth-Pop Anos 80", "#00D1D1", "#FF6B4A"),
    "VCRR": ("vcrr", 93.5, "Hip-Hop, Trap e Drill", "#FACC15", "#D8DEE9"),
    "Worldwide FM": ("worldwide_fm", 89.5, "Grooves Globais e Soul", "#60A5FA", "#F5E6C8"),
}


def main():
    raw = subprocess.check_output(["gh", "api", f"gists/{GIST_ID}"], text=True)
    gist = json.loads(raw)
    data = json.loads(gist["files"]["gtavi-radio.json"]["content"])

    stations_out = []
    for st in data["stations"]:
        name = st["name"].strip()
        if name.lower() == "in-game extras":
            continue
        if name not in STATION_META:
            raise KeyError(f"Unmapped station from Gist: {name}")
        sid, freq_mhz, genre, acc1, acc2 = STATION_META[name]
        tracks = []
        for idx, song in enumerate(st.get("songs", []), start=1):
            sp_uri = song.get("spotify") or ""
            tracks.append(
                {
                    "n": song.get("n", idx),
                    "title": song.get("title", "").strip(),
                    "artist": song.get("artist", "").strip(),
                    "spotifyUri": sp_uri,
                    "durationSec": 210,
                }
            )
        stations_out.append(
            {
                "id": sid,
                "name": name,
                "frequencyMhz": freq_mhz,
                "frequency": f"{freq_mhz:.1f} FM",
                "genre": genre,
                "playlistUrl": st.get("playlist", ""),
                "accentPrimary": acc1,
                "accentSecondary": acc2,
                "tracks": tracks,
            }
        )

    # Sort by FM frequency ascending so the dial needle runs smoothly left -> right!
    stations_out.sort(key=lambda s: s["frequencyMhz"])

    payload = {
        "sourceGist": f"https://gist.github.com/yxssxn/{GIST_ID}",
        "updated": data.get("updated", ""),
        "stationCount": len(stations_out),
        "trackCount": sum(len(s["tracks"]) for s in stations_out),
        "stations": stations_out,
    }

    for rel in ["app/src/main/assets/stations.json", "docs/data/stations.json"]:
        out = ROOT / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")

    sp_count = sum(1 for s in stations_out for t in s["tracks"] if t["spotifyUri"])
    print(f"Synced {len(stations_out)} stations, {payload['trackCount']} tracks ({sp_count} with Spotify URI).")
    print("Frequencies:", ", ".join(f"{s['frequency']} {s['id']}" for s in stations_out))


if __name__ == "__main__":
    main()
