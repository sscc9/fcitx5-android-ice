#!/usr/bin/env python3
"""
Convert Rime Ice (雾凇拼音, https://github.com/iDvel/rime-ice) dictionaries
into a Fcitx5/libime binary `.dict` file and place it in app assets.

Requires: `libime_pinyindict` (from `libime-bin` on Debian/Ubuntu or `libime` on Arch).
Usage:
    python3 scripts/build_rime_ice_dict.py [path/to/rime-ice]
"""
import os
import subprocess
import sys
import tempfile


DICT_FILES = [
    "8105.dict.yaml",
    "base.dict.yaml",
    "ext.dict.yaml",
    "others.dict.yaml",
]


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

    seen = set()
    count = 0
    with tempfile.NamedTemporaryFile("w", encoding="utf-8", suffix=".txt", delete=False) as tmp:
        tmp_path = tmp.name
        for name in DICT_FILES:
            path = os.path.join(cn_dicts, name)
            if not os.path.isfile(path):
                continue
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
                    py_raw = parts[1].strip().lower()
                    if not word or not py_raw or any(ch.isspace() for ch in word):
                        continue
                    syllables = py_raw.split()
                    if not syllables or not all(s.isascii() and s.isalpha() for s in syllables):
                        continue
                    py_joined = "'".join(syllables)
                    key = (word, py_joined)
                    if key in seen:
                        continue
                    seen.add(key)
                    tmp.write(f"{word} {py_joined} 0\n")
                    count += 1

    print(f"Collected {count} unique entries. Compiling {out_dict}...")
    try:
        subprocess.run(["libime_pinyindict", tmp_path, out_dict], check=True)
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)
    print(f"Done: {out_dict}")


if __name__ == "__main__":
    main()
