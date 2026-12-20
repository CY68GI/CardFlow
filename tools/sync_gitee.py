#!/usr/bin/env python3
"""Mirror CardFlow's SHA-256 main branch into the SHA-1 Gitee repository."""

from __future__ import annotations

import argparse
import os
import subprocess
import sys
import tempfile
from pathlib import Path

DEFAULT_GITEE_URL = "git@gitee.com:CY68EWZRY/CardFlow.git"
REPO_ROOT = Path(__file__).resolve().parent.parent


class MirrorError(RuntimeError):
    """Raised when the primary repository or mirror operation is invalid."""


def run_git(args: list[str], *, check: bool = True) -> subprocess.CompletedProcess[bytes]:
    result = subprocess.run(
        ["git", *args],
        cwd=REPO_ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=False,
    )
    if check and result.returncode != 0:
        detail = result.stderr.decode("utf-8", errors="replace").strip()
        raise MirrorError(f"git {' '.join(args)} failed: {detail}")
    return result


def output_text(result: subprocess.CompletedProcess[bytes]) -> str:
    return result.stdout.decode("utf-8", errors="replace").strip()


def ensure_primary_repository() -> str:
    repo_check = run_git(["rev-parse", "--show-toplevel"], check=False)
    if repo_check.returncode != 0:
        raise MirrorError("run this script from inside the CardFlow Git repository")

    object_format = output_text(
        run_git(["rev-parse", "--show-object-format=storage"])
    )
    if object_format != "sha256":
        raise MirrorError(
            "primary repository must use SHA-256; "
            f"found {object_format or 'unknown'}"
        )

    main_check = run_git(["rev-parse", "--verify", "refs/heads/main"], check=False)
    if main_check.returncode != 0:
        raise MirrorError("local branch refs/heads/main does not exist")
    return output_text(main_check)


def import_sha1_mirror(mirror_dir: Path) -> None:
    exporter = subprocess.Popen(
        ["git", "fast-export", "--reencode=no", "refs/heads/main"],
        cwd=REPO_ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
    )
    if exporter.stdout is None or exporter.stderr is None:
        raise MirrorError("failed to start git fast-export")

    importer = subprocess.Popen(
        [
            "git",
            f"--git-dir={mirror_dir}",
            "fast-import",
            "--quiet",
            "--force",
        ],
        stdin=exporter.stdout,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
    )
    exporter.stdout.close()
    importer_stdout, importer_stderr = importer.communicate()
    exporter_stderr = exporter.stderr.read()
    exporter_code = exporter.wait()

    if exporter_code != 0:
        detail = exporter_stderr.decode("utf-8", errors="replace").strip()
        raise MirrorError(f"git fast-export failed: {detail}")
    if importer.returncode != 0:
        detail = importer_stderr.decode("utf-8", errors="replace").strip()
        raise MirrorError(f"git fast-import failed: {detail}")


def mirror_main(remote_url: str) -> tuple[str, str]:
    local_sha256 = ensure_primary_repository()

    with tempfile.TemporaryDirectory(prefix="cardflow-gitee-mirror-") as temp_dir:
        mirror_dir = Path(temp_dir) / "mirror-sha1.git"
        run_git(["init", "--bare", "--object-format=sha1", str(mirror_dir)])

        mirror_format = output_text(
            run_git(
                [
                    f"--git-dir={mirror_dir}",
                    "rev-parse",
                    "--show-object-format=storage",
                ]
            )
        )
        if mirror_format != "sha1":
            raise MirrorError(f"temporary mirror is not SHA-1: {mirror_format}")

        import_sha1_mirror(mirror_dir)
        mirror_sha1 = output_text(
            run_git([f"--git-dir={mirror_dir}", "rev-parse", "refs/heads/main"])
        )

        push = run_git(
            [
                f"--git-dir={mirror_dir}",
                "push",
                "--porcelain",
                remote_url,
                "refs/heads/main:refs/heads/main",
            ],
            check=False,
        )
        if push.returncode != 0:
            detail = push.stderr.decode("utf-8", errors="replace").strip()
            raise MirrorError(f"push to Gitee failed (no force was used): {detail}")

        remote_listing = output_text(
            run_git(["ls-remote", remote_url, "refs/heads/main"])
        )
        remote_sha1 = remote_listing.split()[0] if remote_listing else ""
        if remote_sha1 != mirror_sha1:
            raise MirrorError(
                "Gitee main does not match the generated mirror: "
                f"remote={remote_sha1 or 'missing'}, mirror={mirror_sha1}"
            )

    return local_sha256, mirror_sha1


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description=(
            "Export CardFlow's SHA-256 main branch to a temporary SHA-1 bare "
            "repository and push it to the Gitee mirror."
        )
    )
    parser.add_argument(
        "--remote",
        default=os.environ.get("GITEE_URL", DEFAULT_GITEE_URL),
        help=(
            "Gitee mirror URL or local bare repository path "
            f"(default: {DEFAULT_GITEE_URL})"
        ),
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    try:
        local_sha256, mirror_sha1 = mirror_main(args.remote)
    except MirrorError as error:
        print(f"error: {error}", file=sys.stderr)
        return 1

    print(f"Primary SHA-256 (GitHub/local): {local_sha256}")
    print(f"Mirror  SHA-1   (Gitee):        {mirror_sha1}")
    print(f"Mirrored refs/heads/main to {args.remote}")
    print("The hashes intentionally differ because the object formats differ.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())