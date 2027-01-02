"""독립 앱 JAR를 임시 설정으로 기동해 같은 HTTP 계약을 확인한다."""
import argparse
import base64
import http.cookiejar
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import tempfile
import time
import urllib.error
import urllib.request


def exercise(binary, content, database=None, previous=None, trace=False):
    secret = secrets.token_urlsafe(24)
    hashed = subprocess.check_output(
        ["htpasswd", "-niBC", "6", "editor"], input=secret + "\n", text=True
    ).strip().split(":", 1)[1]
    env = {k: v for k, v in os.environ.items() if k in ("HOME", "LANG", "PATH", "JAVA_HOME", "TMPDIR")}
    for index, user in enumerate(["reader", "editor"]):
        for key, value in dict(USERNAME=user, ROLE=user.upper(), PASSWORD=hashed).items():
            env[f"SOLUTION_ACCESS_ACCOUNTS_{index}_{key}"] = value
    command = ["java", "-jar", str(binary.resolve()),
               "--server.address=127.0.0.1", "--server.port=0"]
    if content and not database:
        command.append("--spring.profiles.active=demo")
    with tempfile.TemporaryDirectory() as tmp:
        if database:
            settings = Path(tmp, "database.properties")
            defaults = ["spring.datasource.url=jdbc:h2:file:" + database.as_posix(),
                        "spring.jpa.hibernate.ddl-auto=validate"]
            if not previous:
                defaults += ["spring.sql.init.mode=always",
                             "spring.sql.init.schema-locations=classpath:db/h2/V001__content.sql,classpath:db/h2/V002__staff_board.sql,classpath:db/h2/V003__staff_comment.sql"]
            settings.write_text("\n".join(defaults) + "\n")
            command.append("--spring.config.additional-location=" + settings.as_uri())
        log = Path(tmp, "app.log")
        with log.open("w") as out:
            app = subprocess.Popen(command, cwd=tmp, env=env, stdout=out, stderr=subprocess.STDOUT)
            try:
                deadline = time.monotonic() + 90
                while time.monotonic() < deadline and app.poll() is None:
                    match = re.search(r"Tomcat started on port (\d+)", log.read_text(errors="replace"))
                    if match:
                        break
                    time.sleep(0.2)
                else:
                    raise RuntimeError("서버 시작 실패")
                origin = "http://127.0.0.1:" + match[1]
                editor = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))

                def request(path, expected, user=None, body=None, token=None):
                    headers = {}
                    if user:
                        encoded = base64.b64encode(f"{user}:{secret}".encode()).decode()
                        headers["Authorization"] = "Basic " + encoded
                    if token:
                        headers["X-CSRF-TOKEN"] = token
                    if body:
                        headers["Content-Type"] = "application/json"
                    client = editor if user == "editor" else urllib.request.build_opener()
                    try:
                        reply = client.open(urllib.request.Request(origin + path, body, headers), timeout=15)
                    except urllib.error.HTTPError as error:
                        reply = error
                    with reply:
                        if reply.code != expected:
                            raise AssertionError(f"{path} HTTP {reply.code}, 기대 {expected}")
                        return reply.headers, reply.read()

                request("/api/me", 401)
                request("/api/manage/status", 403, "reader")
                headers, account = request("/api/me", 200, "editor")
                if b"editor" not in account or b"password" in account:
                    raise AssertionError("본인 조회 응답 확인 필요")
                request("/api/manage/status", 200, "editor")
                if content:
                    payload = b'{"name":"runtime-test"}'
                    request("/api/manage/spaces", 403, "editor", payload)
                    if previous:
                        saved, item = previous
                    else:
                        saved, item = request("/api/manage/spaces", 201, "editor", payload, headers["X-CSRF-TOKEN"])
                    _, found = request(saved["Location"], 200, "editor")
                    if json.loads(item) != json.loads(found) or json.loads(item)["name"] != "runtime-test":
                        raise AssertionError("저장 결과와 조회 결과가 다릅니다")
                    conflict, _ = request("/api/manage/spaces", 409, "editor", payload, headers["X-CSRF-TOKEN"])
                    if trace:
                        rid = conflict["X-Request-ID"]
                        if not rid or ("requestId=" + rid + " status=409") not in log.read_text(errors="replace"):
                            raise AssertionError("중복 요청의 응답과 로그에 공통 요청 식별자가 없습니다")
                        print("PASS 409 request ID")
                print("PASS", binary.name, "401, 403, 200", "CSRF, create, read, conflict" if content else "")
                if content:
                    return saved, item
            except Exception:
                print("\n".join(log.read_text(errors="replace").replace(secret, "***").replace(hashed, "***").splitlines()[-180:]))
                raise
            finally:
                app.terminate()
                try:
                    app.wait(timeout=12)
                except subprocess.TimeoutExpired:
                    app.kill()
                    app.wait()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("binary", type=Path)
    parser.add_argument("--content", action="store_true")
    parser.add_argument("--recover", action="store_true", help="임시 DB 백업을 다른 경로로 복구하고 새 프로세스로 조회")
    parser.add_argument("--previous", type=Path, help="복구 DB를 조회할 이전 JAR")
    parser.add_argument("--trace", action="store_true", help="409 응답과 서버 로그의 요청 ID 대조")
    args = parser.parse_args()
    if args.previous and not args.recover:
        parser.error("--previous는 --recover와 함께 사용합니다")
    if args.recover:
        import shutil
        with tempfile.TemporaryDirectory() as tmp:
            db = Path(tmp, "initial")
            restored = Path(tmp, "restored")
            state = exercise(args.binary, True, db, trace=args.trace)
            shutil.copyfile(db.with_suffix(".mv.db"), restored.with_suffix(".mv.db"))
            start = time.monotonic()
            exercise(args.previous or args.binary, True, restored, state, args.trace and not args.previous)
            print(f"PASS restored H2, validate schema and prior record, {time.monotonic()-start:.2f}s")
    else:
        exercise(args.binary, args.content, trace=args.trace)
