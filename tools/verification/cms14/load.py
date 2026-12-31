"""#14 전용 시험 DB와 로컬 후보에만 요청한다. 사용자마다 HTTP 연결을 재사용한다."""
import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from functools import cache
from http.client import HTTPConnection, HTTPException
import json
import math
import os
from pathlib import Path
import re
import subprocess
from threading import Barrier
from time import perf_counter


BASE = "/site/notices"
PATHS = {"detail": [BASE + "/load14/000001"], "list20": [BASE, BASE + "?page=2"],
         "search": ["/site/search?q=bench14"]}
ALL_PATHS = {**PATHS, "list20single": [BASE + "?size=20"]}
GOALS = {"detail": 100, "list20": 300, "search": 500, "list20single": 300}


def paths(single20):
    return ALL_PATHS if single20 else PATHS


@cache
def expected_rows(page, size, version):
    first = 1 + size * page
    numbers = [f"{i:06d}" for i in range(first, first + size)]
    suffix = "?size=20&amp;page=1" if size == 20 else "?page=2" if page else ""
    links = [BASE + "/load14/" + i + suffix for i in numbers]
    titles = ["bench14-" + i + "-" + (version if i == "000001" else "A") for i in numbers]
    return links, titles


def check(key, page, text):
    if "LEAK14" in text:
        raise ValueError("비공개 또는 타사 표식")
    if key == "detail":
        title = re.findall(r"<h1>\s*bench14-000001-([AB])\s*</h1>", text)
        if len(title) != 1 or re.findall(r"body14-000001-([AB])", text) != title:
            raise ValueError("상세 제목·본문 버전 불일치")
        return title[0]
    if key == "search" and "검색 결과 1000건" not in text:
        raise ValueError("검색 건수 불일치")
    titles = re.findall(r"<strong>\s*([^<]+?)\s*</strong>", text)
    links = re.findall(r'<a class="story"[^>]* href="([^"]+)"', text)
    version = "B" if titles and titles[0] == "bench14-000001-B" else "A"
    expected, expected_titles = expected_rows(page, 20 if key == "list20single" else 12, version)
    if links != expected:
        raise ValueError(f"{page + 1}면 링크 순서·중복·누락 ({len(links)}건, {links[:2]})")
    if titles != expected_titles:
        raise ValueError(f"{page + 1}면 제목 불일치 ({len(titles)}건, {titles[:2]})")
    return version


def read(client, key, seq):
    start = perf_counter()
    calls, version, error = 0, None, None
    try:
        for page, path in enumerate(ALL_PATHS[key]):
            calls += 1
            client.request("GET", path, headers={"X-Request-ID": f"cms14-{seq}-{page}"})
            response = client.getresponse()
            data = response.read()
            if response.status != 200:
                raise ValueError(f"HTTP {response.status}")
            observed = check(key, page, data.decode("utf-8"))
            if page == 0:
                version = observed
    except (HTTPException, OSError, ValueError) as exc:
        error = "timeout" if isinstance(exc, TimeoutError) else str(exc)[:170]
        client.close()
    return dict(route=key, seq=seq, ms=round(1000 * (perf_counter() - start), 3),
                calls=calls, version=version, error=error)


def summary(key, rows, seconds):
    timings = sorted(item["ms"] for item in rows if item["error"] is None)
    errors = Counter(item["error"] for item in rows if item["error"] is not None)
    p95 = timings[math.ceil(len(timings) * .95) - 1] if timings else None
    status = "미측정" if len(timings) < 100 else "달성" if p95 <= GOALS[key] else "미달"
    return dict(count=len(rows), ok=len(timings), errors=errors, timeout=errors["timeout"],
                errorPct=round(100 * (len(rows) - len(timings)) / len(rows), 3),
                successPerSec=round(len(timings) / seconds, 3), p95ms=p95, goalMs=GOALS[key],
                goal=status, versions=Counter(r["version"] for r in rows if not r["error"]),
                slow=sorted(rows, key=lambda item: item["ms"], reverse=True)[:5])


def stage(args, users, index):
    def connect():
        return HTTPConnection("127.0.0.1", args.port, timeout=args.timeout)

    keys = tuple(paths(args.single20))
    warm = connect()
    warmup = [read(warm, key, f"{index}-warm-{i}-{key}")
              for i in range(args.warmup) for key in keys]
    warm.close()
    if any(r["error"] for r in warmup):
        raise RuntimeError(f"예열 오류 {warmup}")
    start = stamp = None

    def begin():
        nonlocal start, stamp
        stamp = datetime.now(timezone.utc).isoformat()
        start = perf_counter()

    gate = Barrier(users + 1, action=begin, timeout=30)

    def visitor(uid):
        client = connect()
        try:
            gate.wait()
            return [read(client, keys[i % len(keys)], f"{index}-{i}")
                    for i in range(uid, len(keys) * args.samples, users)]
        finally:
            client.close()

    write = None
    with ThreadPoolExecutor(max_workers=users) as pool:
        readers = [pool.submit(visitor, i) for i in range(users)]
        gate.wait()
        if args.psql:
            writer = subprocess.Popen([args.psql, "-X", "-q", "-w", "-v", "ON_ERROR_STOP=1",
                                       "-f", str(Path(__file__).with_name("change.sql"))],
                                      stdout=subprocess.DEVNULL)
        rows = [row for reader in readers for row in reader.result()]
        seconds = perf_counter() - start
        if args.psql:
            overlap = writer.poll() is not None
            if writer.wait(timeout=60):
                raise RuntimeError("수정·발행 트랜잭션 실패")
            after = connect()
            versions = [read(after, key, f"{index}-after-{key}") for key in keys]
            after.close()
            before = warmup[0]["version"]
            changed = all(not r["error"] and r["version"] != before for r in versions)
            write = dict(before=before, after=versions, committedDuringRead=overlap, changed=changed)
    return dict(users=users, utc=stamp, seconds=round(seconds, 4), requests=sum(r["calls"] for r in rows),
                operations=len(rows), operationsPerSec=round(len(rows) / seconds, 3),
                requestsPerSec=round(sum(r["calls"] for r in rows) / seconds, 3),
                warmup=warmup, write=write,
                routes={key: summary(key, [r for r in rows if r["route"] == key], seconds) for key in keys})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--users", default="1,100,150")
    parser.add_argument("--samples", type=int, default=100)
    parser.add_argument("--warmup", type=int, default=1)
    parser.add_argument("--timeout", type=float, default=30)
    parser.add_argument("--psql")
    parser.add_argument("--single20", action="store_true", help="기존 두 면 조회와 별도로 목록 20건 한 번에 조회")
    args = parser.parse_args()
    routes = paths(args.single20)
    users = [int(s) for s in args.users.split(",")]
    if min(users) < 1 or max(users) > len(routes) * args.samples or args.warmup < 0 or args.timeout <= 0:
        parser.error("단계별 사용자 수는 1 이상 전체 작업 수 이하여야 합니다. 예열과 제한 시간도 확인하세요.")
    if args.psql and (os.environ.get("PGHOST") != "127.0.0.1" or not args.warmup
                      or os.environ.get("PGHOSTADDR", "127.0.0.1") != "127.0.0.1"
                      or not all(os.environ.get(k) for k in ["PGDATABASE", "PGUSER", "PGPORT"])):
        parser.error("쓰기 시험은 격리한 로컬 PGHOST=127.0.0.1, PGPORT, PGDATABASE, PGUSER 및 예열 필요")
    result = dict(paths=routes, timeoutSec=args.timeout, samplesPerRoute=args.samples,
                  warmupPerRoute=args.warmup, metric="정상 작업 최근접 순위 p95, list20은 12개씩 두 면 순차 조회"
                  + (", list20single은 단일 요청 20건" if args.single20 else ""),
                  stages=[])
    args.out.parent.mkdir(parents=True, exist_ok=True)
    failed = False
    for index, count in enumerate(users):
        run = stage(args, count, index)
        result["stages"].append(run)
        args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        failed |= any(r["errors"] for r in run["routes"].values())
        failed |= bool(run["write"] and not run["write"]["changed"])
        print(count, run["seconds"], {k: v["p95ms"] for k, v in run["routes"].items()}, flush=True)
    return int(failed)


if __name__ == "__main__":
    raise SystemExit(main())
