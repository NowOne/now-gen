"""#11 설치 후보를 임시 PostgreSQL에만 연결한다. Windows에서 새 작업 폴더를 사용한다."""
import argparse
import hashlib
import os
from pathlib import Path
import secrets
import subprocess
import time

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
HOME = ROOT / "build/accept14"
BIN = HOME / "pgsql/bin"
DATA = HOME / "cluster"
JAR_HASH = "2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac"


def env():
    return dict(os.environ, PGUSER="cms14", PGHOST="127.0.0.1", PGPORT="15414", PGDATABASE="postgres",
                PGHOSTADDR="127.0.0.1", PGCLIENTENCODING="UTF8", PGPASSWORD=(HOME/"local.key").read_text().strip())


def sql(*args):
    subprocess.run([BIN/"psql.exe","-X","-w","-v","ON_ERROR_STOP=1",*args],env=env(),check=True)


def serve():
    with (HOME/"local.key").open("x") as f:
        f.write(secrets.token_hex(24))
    subprocess.run([BIN/"initdb.exe","-D", DATA, "-U","cms14","-A","scram-sha-256",
                    "--pwfile", HOME/"local.key","--locale=C","-E","UTF8"],check=True)
    db = subprocess.Popen([BIN/"postgres.exe","-D",DATA,"-h","127.0.0.1","-p","15414",
        "-c","shared_preload_libraries=pg_stat_statements","-c","track_io_timing=on",
        "-c","shared_buffers=256MB","-c","max_connections=60"],stdout=(HOME/"pg.log").open("w"),stderr=subprocess.STDOUT)
    try:
        for _ in range(120):
            if db.poll() is not None:
                raise RuntimeError("PostgreSQL 기동 실패")
            if not subprocess.call([BIN/"pg_isready.exe","-q"],env=env()):
                break
            time.sleep(.5)
        sql("-c","CREATE EXTENSION pg_stat_statements", "-1","-f",ROOT/"database/postgres/schema.sql")
        (HOME/"ready").touch()
        until = time.monotonic()+7200
        while not (HOME/"shutdown").exists() and time.monotonic()<until and db.poll() is None:
            time.sleep(1)
    finally:
        if db.poll() is None:
            subprocess.run([BIN/"pg_ctl.exe","stop","-m","fast","-D",DATA],check=True)


def app(jar, expected_hash=JAR_HASH):
    if hashlib.file_digest(jar.open("rb"),"sha256").hexdigest()!=expected_hash:
        raise ValueError("시험 후보 체크섬 불일치")
    url="jdbc:postgresql://127.0.0.1:15414/postgres"
    opts=["-Xmx1536m","-jar",jar.resolve(),"--server.address=127.0.0.1","--server.port=18114",
          "--spring.profiles.active=test","--spring.profiles.group.test=test-db,http-upload",
          "--custapp.dbname=postgresql","--custapp.querydsl.dbname=postgresql",
          "--spring.datasource.hikari.connection-init-sql=SET enable_seqscan=off",
          "--spring.datasource.url="+url,"--spring.datasource.hikari.jdbc-url="+url,
          "--spring.datasource.username=cms14","--spring.datasource.hikari.username=cms14",
          "--spring.datasource.driver-class-name=org.postgresql.Driver",
          "--spring.datasource.hikari.driver-class-name=org.postgresql.Driver",
          "--spring.datasource.hikari.maximum-pool-size=10",
          "--spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
          "--spring.sql.init.mode=never","--spring.jpa.hibernate.ddl-auto=none",
          "--spring.jpa.properties.hibernate.hbm2ddl.auto=none","--spring.jpa.properties.hibernate.show_sql=false",
          "--logging.level.root=WARN","--logging.level.org.hibernate.SQL=OFF","--logging.level.com.nowone=WARN",
          "--now.a2ui.directory="+str(HOME),"--file.upload.path="+str(HOME/"uploads"),
          "--now.cms.site.company=corpcompany0001","--now.cms.site.notices=notice",
          "--now.cms.site.news=news","--now.cms.site.faq=faq"]
    password=env()["PGPASSWORD"]
    server=subprocess.Popen(["java",*opts],cwd=HOME,stdout=(HOME/"server.log").open("w"),stderr=subprocess.STDOUT,
        env=dict(os.environ,SPRING_DATASOURCE_PASSWORD=password,SPRING_DATASOURCE_HIKARI_PASSWORD=password))
    (HOME/"java.pid").write_text(str(server.pid))
    try:
        until=time.monotonic()+7200
        while server.poll() is None and time.monotonic()<until and not (HOME/"shutdown").exists() and not (HOME/"stop-app").exists():
            time.sleep(1)
    finally:
        if server.poll() is None:
            server.terminate()
            server.wait()


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action",choices=["serve","seed","app","tune","shutdown"])
    parser.add_argument("--jar",type=Path)
    parser.add_argument("--sha256", default=JAR_HASH, help="비교할 로컬 빌드의 SHA-256. 기본은 #11 고정 후보")
    cmd=parser.parse_args()
    if cmd.action=="serve":
        serve()
    elif cmd.action=="app":
        app(cmd.jar, cmd.sha256)
    elif cmd.action=="tune":
        sql("-f",HERE/"tune.sql")
    elif cmd.action=="seed":
        sql("-f",HERE/"seed.sql","-c","VACUUM ANALYZE")
    else:
        (HOME/"shutdown").touch()
