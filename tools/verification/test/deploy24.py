"""#24 전용 PostgreSQL 서버에서 앱을 중지한 뒤 백업, 이관, 복귀 단계별로 실행한다."""
import hashlib
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

HOME = Path(__file__).resolve().parents[3] / "build/accept24"
BACKUP = HOME / "backup"
DB = "now_deploy_24"
USER = "now_test24"


def external_config():
    """두 고정 JAR에 같은 PostgreSQL 방언을 공급한다. 권한 조건과 바인딩은 유지한다."""
    from xml.etree import ElementTree

    xml = HOME.parents[1] / "solutions/admin/src/main/resources/dbquery/db.query.common.xml"
    clock = "DATEDIFF('MILLISECOND', TIMESTAMP '1970-01-01 00:00:00', CURRENT_TIMESTAMP())"
    prefix = "LOCATE(CONCAT(ancestor.full_path, '/'), r.full_path)"
    queries = {}
    for entry in ElementTree.parse(xml).findall("entry"):
        text = entry.text or ""
        if clock in text or prefix in text:
            queries[entry.attrib["key"]] = text.replace(
                clock, "CAST(FLOOR(EXTRACT(EPOCH FROM CURRENT_TIMESTAMP) * 1000) AS BIGINT)"
            ).replace(prefix, "STRPOS(r.full_path, CONCAT(ancestor.full_path, '/'))")
    if len(queries) != 5:
        raise ValueError("권한 SQL 변경 확인 필요")
    return json.dumps(queries)


def pg(command, *args, data=None):
    return subprocess.run(
        ["docker", "exec", "-i", "now-gen-pg-db-1", command, "-U", USER, "-d", DB, *args],
        input=data, stdout=subprocess.PIPE, check=True
    ).stdout


def query(statement):
    return pg("psql", "-X", "-qAt", "-v", "ON_ERROR_STOP=1", data=statement.encode()).decode().strip()


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def manifest(folder):
    files = {p.relative_to(folder).as_posix(): digest(p)
             for p in sorted((folder / "uploads").rglob("*")) if p.is_file()}
    if not files:
        raise ValueError("첨부 원본 없음")
    return files


def snapshot():
    # 행 순서와 물리 저장 위치가 달라도 모든 테이블의 행 내용과 개수를 비교한다.
    sql = query("""SELECT string_agg(format(
        'SELECT %L, count(*), md5(coalesce(string_agg(h, '''' ORDER BY h), ''''))
         FROM (SELECT md5(row_to_json(t)::text) h FROM public.%I t) s;', tablename, tablename),
         E'\\n' ORDER BY tablename) FROM pg_tables WHERE schemaname='public'""")
    rows = query(sql).splitlines()
    if len(rows) != 58:
        raise ValueError("전용 시험 스키마의 테이블 수 불일치")
    return rows


def run(phase):
    if phase == "config":
        HOME.mkdir(exist_ok=True, parents=True)
        with (HOME / "postgres.yaml").open("x", encoding="utf8") as output:
            output.write(external_config())
        return
    if (HOME / "postgres.yaml").read_text(encoding="utf8") != external_config():
        raise ValueError("외부 설정 불일치")
    if query("SELECT count(*) FROM pg_stat_activity WHERE datname=current_database() AND pid<>pg_backend_pid()") != "0":
        raise RuntimeError("앱과 DB 연결을 먼저 종료하세요")
    archive = BACKUP / "public.dump"
    metadata = BACKUP / "checks.json"
    if phase == "backup":
        BACKUP.mkdir()
        source = HOME / "previous"
        shutil.copyfile(source / "cms.jar", BACKUP / "cms.jar")
        shutil.copytree(source / "uploads", BACKUP / "uploads")
        archive.write_bytes(pg("pg_dump", "-Fc", "-n", "public", "-O", "-x"))
        if manifest(source) != manifest(BACKUP) or digest(source / "cms.jar") != digest(BACKUP / "cms.jar"):
            raise ValueError("백업 불일치")
        metadata.write_text(json.dumps(dict(db=digest(archive), jar=digest(source / "cms.jar"),
                                            files=manifest(source), rows=snapshot())), encoding="utf8")
        return
    checks = json.loads(metadata.read_text(encoding="utf8"))
    if digest(archive) != checks["db"] or digest(BACKUP / "cms.jar") != checks["jar"] or manifest(BACKUP) != checks["files"]:
        raise ValueError("원본 백업 체크섬 불일치")
    target = HOME / phase
    target.mkdir()
    shutil.copytree(BACKUP / "uploads", target / "uploads")
    # 기존 스키마는 보관하고 새 public에 DB를 복원한다. 실패 시 스키마 전환도 롤백한다.
    old = {"candidate": "before24", "restored": "candidate24"}[phase]
    restore = subprocess.run(["docker", "exec", "-i", "now-gen-pg-db-1", "pg_restore", "--file=-", "-O", "-x"],
                             input=archive.read_bytes(), stdout=subprocess.PIPE, check=True).stdout
    pg("psql", "-X", "-q", "-1", "-v", "ON_ERROR_STOP=1", "-f", "-",
       data=f"ALTER SCHEMA public RENAME TO {old};\n".encode() + restore)
    if snapshot() != checks["rows"] or manifest(target) != checks["files"]:
        raise ValueError("이관 데이터 불일치")
    print(phase, len(checks["rows"]), len(checks["files"]), checks["db"])


if __name__ == "__main__":
    step, = sys.argv[1:]
    if step not in ("config", "backup", "candidate", "restored"):
        raise ValueError(step)
    start = time.time()
    run(step)
    with (HOME / "timeline").open("a") as log:
        print(time.time(), step, "verified", time.time() - start, file=log)
