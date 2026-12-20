#!/usr/bin/env python3
"""Convert the supplied CET4 and CET6 text word lists into JSON assets."""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from dataclasses import dataclass
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SOURCE_DIR = Path(r"C:\Download\Download_Temps")
DEFAULT_OUTPUT_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "wordbooks"

CJK_RE = re.compile(r"[\u3400-\u9fff]")
HEADWORD_RE = re.compile(r"^[A-Za-z][A-Za-z0-9'’./,()\- ]*$")
POS_WORDS = (
    "interj",
    "modal",
    "art",
    "pron",
    "prep",
    "conj",
    "num",
    "aux",
    "adj",
    "adv",
    "vt",
    "vi",
    "ad",
    "n",
    "v",
    "a",
    "pl",
    "int",
)
POS_PATTERN = "(?:" + "|".join(POS_WORDS) + ")"
POS_TOKEN_PATTERN = rf"(?:{POS_PATTERN}\.|{POS_PATTERN}(?![A-Za-z]))"
POS_START_RE = re.compile(
    rf"^({POS_TOKEN_PATTERN}(?:(?:\s*[&/]\s*|\s*){POS_TOKEN_PATTERN})*)",
    re.IGNORECASE,
)
DOTTED_POS_RE = re.compile(rf"(?<![A-Za-z]){POS_PATTERN}\.", re.IGNORECASE)
POS_DOT_FIX_RE = re.compile(
    r"(?i)\b(" + "|".join(POS_WORDS) + r")[·]"
)
LEADING_NOTES_RE = re.compile(r"^(?P<notes>(?:[(（][^)）]*[)）]\s*)+)")
WHITESPACE_RE = re.compile(r"\s+")


@dataclass(frozen=True)
class BookSpec:
    code: str
    name: str
    default_source_name: str


BOOK_SPECS = (
    BookSpec(code="cet4", name="CET4", default_source_name="CET4_edited.txt"),
    BookSpec(code="cet6", name="CET6", default_source_name="CET6_edited.txt"),
)


def normalize_whitespace(value: str) -> str:
    return WHITESPACE_RE.sub(" ", value).strip()


def normalized_headword_key(word: str) -> str:
    return WHITESPACE_RE.sub("", word).casefold()


def parse_pos_and_meaning(remainder: str) -> tuple[str, str] | None:
    work = remainder.replace("\uf05d", "").replace("\ufeff", "").strip()
    work = work.lstrip(" ,;/·")
    work = POS_DOT_FIX_RE.sub(r"\1.", work)

    first_cjk = CJK_RE.search(work)
    if first_cjk is None:
        return None

    notes = ""
    tail = work
    notes_match = LEADING_NOTES_RE.match(tail)
    if notes_match is not None:
        notes = notes_match.group("notes").strip()
        tail = tail[notes_match.end() :].lstrip()

    pos_match = POS_START_RE.match(tail)
    if pos_match is not None:
        part_of_speech = normalize_whitespace(pos_match.group(1))
        after_pos = tail[pos_match.end() :].lstrip()
        meaning = f"{notes} {after_pos}".strip() if notes else after_pos
    else:
        prefix = work[: first_cjk.start()].strip()
        if not notes and re.fullmatch(r"[A-Za-z][A-Za-z.·&/]*", prefix):
            # Preserve a small number of source abbreviations/typos as their
            # original part-of-speech text instead of discarding them.
            part_of_speech = prefix
            meaning = work[len(prefix) :].lstrip()
        else:
            part_of_speech = ""
            meaning = work

    meaning = normalize_whitespace(meaning)
    if not meaning or CJK_RE.search(meaning) is None:
        return None
    return normalize_whitespace(part_of_speech), meaning


def parse_entry(raw_line: str) -> tuple[dict[str, object] | None, str]:
    line = raw_line.replace("\ufeff", "").replace("\uf05d", "").strip()
    if not line:
        return None, "skipped_blank"
    if CJK_RE.search(line) is None:
        return None, "skipped_without_chinese"

    if "[" in line:
        before_bracket, after_bracket = line.split("[", 1)
        if "]" not in after_bracket:
            return None, "skipped_malformed"
        phonetic, remainder = after_bracket.split("]", 1)
        word = before_bracket.strip()
    else:
        parts = line.split(maxsplit=1)
        if len(parts) != 2:
            return None, "skipped_malformed"
        word, rest = parts
        dotted_pos = DOTTED_POS_RE.search(rest)
        if dotted_pos is not None:
            before_pos = rest[: dotted_pos.start()].strip(" /")
            if before_pos and CJK_RE.search(before_pos) is None:
                phonetic = before_pos
                remainder = rest[dotted_pos.start() :]
            else:
                phonetic = ""
                remainder = rest
        else:
            phonetic = ""
            remainder = rest

    # The source uses an IPA stress mark inside "oˈclock"; in a headword it is
    # an apostrophe. Parenthesized variants such as toward(s) remain intact.
    word = normalize_whitespace(word.replace("ˈ", "'"))
    if not HEADWORD_RE.fullmatch(word):
        return None, "skipped_malformed"

    parsed = parse_pos_and_meaning(remainder)
    if parsed is None:
        return None, "skipped_malformed"
    part_of_speech, meaning = parsed

    return (
        {
            "word": word,
            "phonetic": normalize_whitespace(phonetic.strip(" /")),
            "partOfSpeech": part_of_speech,
            "meaning": meaning,
        },
        "",
    )


def build_book(spec: BookSpec, source_path: Path) -> tuple[dict[str, object], Counter[str]]:
    if not source_path.is_file():
        raise FileNotFoundError(f"source file not found: {source_path}")

    text = source_path.read_text(encoding="utf-8-sig")
    stats: Counter[str] = Counter()
    entries: list[dict[str, object]] = []
    seen: set[str] = set()

    for raw_line in text.splitlines():
        stats["source_lines"] += 1
        entry, reason = parse_entry(raw_line)
        if entry is None:
            stats[reason] += 1
            continue

        key = normalized_headword_key(str(entry["word"]))
        if key in seen:
            stats["duplicates_removed"] += 1
            continue
        seen.add(key)
        entry["sourceOrder"] = len(entries)
        entries.append(entry)

    if not entries:
        raise ValueError(f"{spec.code}: no valid entries were parsed")

    for entry in entries:
        if set(entry) != {"word", "phonetic", "partOfSpeech", "meaning", "sourceOrder"}:
            raise ValueError(f"{spec.code}: unexpected entry fields for {entry.get('word')}")
        if CJK_RE.search(str(entry["meaning"])) is None:
            raise ValueError(f"{spec.code}: entry has no Chinese meaning: {entry['word']}")

    stats["kept"] = len(entries)
    stats["empty_phonetic"] = sum(not entry["phonetic"] for entry in entries)
    stats["empty_part_of_speech"] = sum(not entry["partOfSpeech"] for entry in entries)
    return {"code": spec.code, "name": spec.name, "words": entries}, stats


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description=(
            "Convert CET4_edited.txt and CET6_edited.txt into normalized JSON "
            "assets for the CardFlow Android app."
        )
    )
    parser.add_argument(
        "--cet4",
        type=Path,
        default=DEFAULT_SOURCE_DIR / "CET4_edited.txt",
        help="Path to CET4_edited.txt",
    )
    parser.add_argument(
        "--cet6",
        type=Path,
        default=DEFAULT_SOURCE_DIR / "CET6_edited.txt",
        help="Path to CET6_edited.txt",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=DEFAULT_OUTPUT_DIR,
        help=f"Directory for generated JSON files (default: {DEFAULT_OUTPUT_DIR})",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    sources = {"cet4": args.cet4, "cet6": args.cet6}
    outputs: list[tuple[BookSpec, dict[str, object], Counter[str]]] = []

    try:
        for spec in BOOK_SPECS:
            book, stats = build_book(spec, sources[spec.code])
            outputs.append((spec, book, stats))
    except (OSError, UnicodeError, ValueError) as error:
        print(f"error: {error}", file=sys.stderr)
        return 1

    try:
        args.output_dir.mkdir(parents=True, exist_ok=True)
        for spec, book, stats in outputs:
            target = args.output_dir / f"{spec.code}.json"
            payload = json.dumps(book, ensure_ascii=False, indent=2) + "\n"
            json.loads(payload)
            target.write_text(payload, encoding="utf-8", newline="\n")
            print(
                f"{spec.code}: {stats['kept']} entries; "
                f"duplicates={stats['duplicates_removed']}, "
                f"blank={stats['skipped_blank']}, "
                f"no_cjk={stats['skipped_without_chinese']}, "
                f"malformed={stats['skipped_malformed']}, "
                f"empty_phonetic={stats['empty_phonetic']}, "
                f"empty_pos={stats['empty_part_of_speech']}"
            )
    except OSError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1

    return 0


if __name__ == "__main__":
    raise SystemExit(main())