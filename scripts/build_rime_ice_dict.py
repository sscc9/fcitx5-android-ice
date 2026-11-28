#!/usr/bin/env python3
"""
Convert Rime Ice (雾凇拼音, https://github.com/iDvel/rime-ice) dictionaries
into a Fcitx5/libime binary `.dict` file and place it in app assets.

Route A offline enhancement:
- Incorporates `8105.dict.yaml`, `base.dict.yaml`, `tencent.dict.yaml` (modern
  colloquial 3-6 char phrases annotated via 8105 readings), `ext.dict.yaml`,
  and `others.dict.yaml`.
- Calibrates real word frequencies into libime's negative log10 `cost` scale
  so high-frequency words and modern phrases consistently rank ahead of rare
  entries in both whole-sentence decoding and next-word prediction.

Requires: `libime_pinyindict` (from `libime-bin` on Debian/Ubuntu or `libime` on Arch).
Usage:
    python3 scripts/build_rime_ice_dict.py [path/to/rime-ice]
"""
import math
import os
import subprocess
import sys
import tempfile


ANNOTATED_DICTS = [
    ("8105.dict.yaml", "core"),
    ("base.dict.yaml", "core"),
    ("ext.dict.yaml", "ext"),
    ("others.dict.yaml", "ext"),
]

TENCENT_DICT = "tencent.dict.yaml"


def parse_weight(raw: str) -> float:
    raw = raw.strip()
    if not raw or raw.endswith("%"):
        return 0.0
    try:
        return max(0.0, float(raw))
    except ValueError:
        return 0.0


def weight_to_libime_cost(weight: float, tier: str) -> float:
    """
    Map Rime positive integer frequency weights to libime's negative log10 cost
    scale (higher / closer to 0.0 = higher priority; added to KenLM log10 score).
    """
    log_w = math.log10(max(weight, 1.0))
    if tier == "core":
        # 8105 & base: [-2.20, -0.10]
        norm = min(log_w, 7.0) / 7.0
        return round(-0.10 - 2.10 * (1.0 - norm), 4)
    if tier == "tencent":
        # Modern colloquial 3-6 char phrases: [-1.85, -1.25]
        norm = min(log_w, 4.0) / 4.0
        return round(-1.25 - 0.60 * (1.0 - norm), 4)
    # ext & others: [-3.00, -1.55] so rare terms never hijack common predictions
    norm = min(log_w, 6.0) / 6.0
    return round(-1.55 - 1.45 * (1.0 - norm), 4)


def valid_syllables(py_raw: str) -> list[str] | None:
    syllables = py_raw.strip().lower().split()
    if not syllables or not all(s.isascii() and s.isalpha() for s in syllables):
        return None
    return syllables


def load_char_readings(path_8105: str) -> dict[str, str]:
    """
    Build single-char -> primary (highest-weight) pinyin map from 8105.dict.yaml.
    Matches rime-ice's design for tencent.dict.yaml (which excludes ambiguous
    polyphones and relies on 8105 primary readings).
    """
    best: dict[str, tuple[float, str]] = {}
    in_body = False
    with open(path_8105, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not in_body:
                if line == "...":
                    in_body = True
                continue
            if not line or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) < 2:
                continue
            ch = parts[0].strip()
            if len(ch) != 1 or ch.isspace():
                continue
            syllables = valid_syllables(parts[1])
            if not syllables or len(syllables) != 1:
                continue
            w = parse_weight(parts[2]) if len(parts) >= 3 else 1.0
            prev = best.get(ch)
            if prev is None or w > prev[0]:
                best[ch] = (w, syllables[0])
    return {ch: py for ch, (_, py) in best.items()}


def main() -> None:
    repo_root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    rime_ice_dir = sys.argv[1] if len(sys.argv) > 1 else os.path.join(repo_root, "..", "rime-ice")
    cn_dicts = os.path.join(rime_ice_dir, "cn_dicts")
    if not os.path.isdir(cn_dicts):
        sys.exit(f"cn_dicts directory not found at {cn_dicts}. Clone https://github.com/iDvel/rime-ice first.")

    out_dir = os.path.join(
        repo_root, "app", "src", "main", "assets", "usr", "share", "fcitx5", "pinyin", "dictionaries"
    )
    os.makedirs(out_dir, exist_ok=True)
    out_dict = os.path.join(out_dir, "rime-ice.dict")

    # (word, py_joined) -> best (highest / least negative) libime cost
    entries: dict[tuple[str, str], float] = {}
    stats: dict[str, int] = {}

    for name, tier in ANNOTATED_DICTS:
        path = os.path.join(cn_dicts, name)
        if not os.path.isfile(path):
            continue
        added = 0
        in_body = False
        with open(path, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not in_body:
                    if line == "...":
                        in_body = True
                    continue
                if not line or line.startswith("#"):
                    continue
                parts = line.split("\t")
                if len(parts) < 2:
                    continue
                word = parts[0].strip()
                if not word or any(ch.isspace() for ch in word):
                    continue
                syllables = valid_syllables(parts[1])
                if not syllables:
                    continue
                w = parse_weight(parts[2]) if len(parts) >= 3 else 0.0
                cost = weight_to_libime_cost(w, tier)
                key = (word, "'".join(syllables))
                prev = entries.get(key)
                if prev is None:
                    entries[key] = cost
                    added += 1
                elif cost > prev:
                    entries[key] = cost
        stats[name] = added

    # Annotate tencent.dict.yaml (modern colloquial 3-6 char phrases) using 8105 primary readings
    path_8105 = os.path.join(cn_dicts, "8105.dict.yaml")
    path_tencent = os.path.join(cn_dicts, TENCENT_DICT)
    if os.path.isfile(path_8105) and os.path.isfile(path_tencent):
        char_map = load_char_readings(path_8105)
        added_tencent = 0
        in_body = False
        with open(path_tencent, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not in_body:
                    if line == "...":
                        in_body = True
                    continue
                if not line or line.startswith("#"):
                    continue
                parts = line.split("\t")
                word = parts[0].strip()
                # Keep clean 3-6 char modern phrases, skip '〇' numeric noise
                if not (3 <= len(word) <= 6) or "〇" in word or any(ch.isspace() for ch in word):
                    continue
                pys = []
                ok = True
                for ch in word:
                    py = char_map.get(ch)
                    if py is None:
                        ok = False
                        break
                    pys.append(py)
                if not ok:
                    continue
                w = parse_weight(parts[1]) if len(parts) >= 2 else 100.0
                cost = weight_to_libime_cost(w, "tencent")
                key = (word, "'".join(pys))
                if key not in entries:
                    entries[key] = cost
                    added_tencent += 1
        stats[TENCENT_DICT] = added_tencent

    print("Dictionary breakdown:", stats)
    print(f"Total unique entries: {len(entries)}. Compiling {out_dict}...")

    with tempfile.NamedTemporaryFile("w", encoding="utf-8", suffix=".txt", delete=False) as tmp:
        tmp_path = tmp.name
        for (word, py_joined), cost in entries.items():
            tmp.write(f"{word} {py_joined} {cost}\n")

    try:
        subprocess.run(["libime_pinyindict", tmp_path, out_dict], check=True)
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)
    size_mb = os.path.getsize(out_dict) / (1024 * 1024)
    print(f"Done: {out_dict} ({size_mb:.2f} MB)")


if __name__ == "__main__":
    main()
