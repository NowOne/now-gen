"""Smoke-test the executable HR server against an isolated, in-memory H2 database."""
import argparse
import copy
import hashlib
import http.cookiejar
import io
import json
import math
import re
import secrets
import subprocess
import tempfile
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from html import unescape
from html.parser import HTMLParser
from pathlib import Path

LOGIN = "/mng/login"
QUERY = "query { hrUser { listWithPage { totalCount } } }"


def check(condition, description):
    if not condition:
        raise AssertionError(description)


def assembly(jar, minimal):
    with zipfile.ZipFile(jar) as bundle:
        names = bundle.namelist()
        classes = "BOOT-INF/classes/"
        libraries = [Path(name).name for name in names if name.startswith("BOOT-INF/lib/")]
        application = classes + "application.yml"
        resources = [name[len(classes):] for name in names if name.startswith(classes)]
        if application in names:
            config = bundle.read(application).decode("utf-8")
        else:
            module = next((name for name in names if name.startswith("BOOT-INF/lib/now-admin-mvc-server-minimal-")), None)
            check(module is not None, "최소 서버 모듈과 application.yml이 필요하다")
            with zipfile.ZipFile(io.BytesIO(bundle.read(module))) as platform:
                resources += platform.namelist()
                config = platform.read("application.yml").decode("utf-8")
        check(any(name.startswith("now-hr-application-") for name in libraries), "HR 서비스 JAR가 필요하다")
        check(any(name.startswith("now-hr-persistence-jpa-") for name in libraries), "HR 영속성 JAR가 필요하다")
        cms = any(name.startswith("now-cms-") for name in libraries)
        check(cms != minimal, "최소 JAR에는 CMS 의존성을 넣을 수 없다" if minimal else "관리자 JAR에는 CMS가 있어야 한다")
        # 라이브러리 내부까지 열어 복사본과 누락을 모두 검사한다.
        for jar_name in names:
            if jar_name.startswith("BOOT-INF/lib/now-") and jar_name.endswith(".jar") and \
                    not jar_name.startswith("BOOT-INF/lib/now-admin-mvc-server-minimal-"):
                with zipfile.ZipFile(io.BytesIO(bundle.read(jar_name))) as component:
                    resources.extend(component.namelist())
        schemas = [path for path in resources if path.startswith("graphqlall/") and path.endswith(".graphqls")]
        check(len(schemas) == len(set(schemas)), "업무 스키마가 중복됐다")
        check({"graphqlall/root.schema.graphqls", "graphqlall/common.graphqls"} <= set(schemas), "공통 스키마 누락")
        check(not any(path.startswith("graphql/mvc.") for path in resources), "구형 스키마가 남아 있다")
        domains = {"share", "corp", "ct", "login", "hr", "am", "flm"}
        if not minimal:
            domains.add("cms")
            check("config/optional/cfg.template.mappings.xml" in resources and
                  "sql/h2/init-cms-data.sql" in resources, "CMS 설정 또는 초기 데이터 누락")
        for domain in domains:
            for role in ("api", "application", "persistence-jpa", "graphql", "starter"):
                artifact = f"now-{domain}-{role}-"
                check(sum(bool(re.match(re.escape(artifact) + r"\d", name)) for name in libraries) == 1,
                      f"업무 모듈 누락 또는 중복 {artifact}")
            check(any(name.startswith(f"graphqlall/{domain}/") for name in schemas), f"{domain} 스키마 누락")
        if minimal:
            forbidden = ("graphqlall/cms/", "sql/h2/optional/", "sql/h2/init-cms-data.sql",
                         "config/optional/")
            check(not any(name.startswith(path) for path in forbidden for name in resources),
                  "최소 JAR에 선택 모듈 리소스가 남아 있다")
            blocked = ("now-ai-", "spring-ai-", "spring-data-redis-", "lettuce-core-",
                       "spring-rabbit-", "kafka-clients-")
            check(not any(name.startswith(blocked) for name in libraries), "최소 JAR에 AI 또는 외부 인프라 클라이언트가 있다")
        locations = re.findall(r"^\s*- ((?:optional:)?classpath:/sql/h2/[^\s]+)\s*$", config, re.MULTILINE)
        check(locations and "classpath:/sql/h2/init-hr-data.sql" in locations, "HR 기본 데이터 설정이 필요하다")
        return locations


class Form(HTMLParser):
    def __init__(self, html):
        super().__init__()
        self.fields = {}
        self.meta = {}
        self.inside = False
        self.feed(html)

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "meta" and values.get("name"):
            self.meta[values["name"]] = values.get("content")
        if tag == "form":
            self.inside = values.get("id") == "signin-form"
        if self.inside and tag == "input" and values.get("type") == "hidden" and values.get("name"):
            self.fields[values["name"]] = values.get("value", "")

    def handle_endtag(self, tag):
        if tag == "form":
            self.inside = False


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, msg, headers, newurl):
        return None


def client():
    cookies = http.cookiejar.CookieJar()
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cookies), NoRedirect()), cookies


def send(opener, url, body=None, headers=None):
    request = urllib.request.Request(url, data=body, headers=headers or {})
    try:
        response = opener.open(request, timeout=15)
    except urllib.error.HTTPError as exc:
        response = exc
    with response:
        return response.code, response.headers, response.read().decode("utf-8")


def browser_assets(origin, anonymous, allowed, login_page, admin_page):
    for opener, html, entry in [(anonymous, login_page, "auth"), (allowed, admin_page, "nowjs")]:
        urls = [unescape(url) for url in re.findall(r'(?:src|href)="(/webjars/nowjs/[^"]+)"', html)]
        for extension, mime in [("css", "text/css"), ("js", "javascript")]:
            filename = f"/dist/vite/{entry}.min.{extension}"
            matches = [url for url in urls if urllib.parse.urlparse(url).path.endswith(filename)]
            check(len(matches) == 1, f"필수 번들 참조 불일치 {filename}")
            status, headers, body = send(opener, origin + matches[0])
            check(status == 200 and mime in headers.get("Content-Type", "") and body.strip(),
                  f"필수 번들 응답 오류 HTTP {status} {filename}")
            if extension == "js":
                for chunk in set(re.findall(r'"(\./assets/[a-zA-Z0-9_.-]+\.js)"', body)):
                    url = urllib.parse.urljoin(matches[0], chunk)
                    status, headers, text = send(opener, origin + url)
                    check(status == 200 and "javascript" in headers.get("Content-Type", "") and text.strip(),
                          f"공유 스크립트 응답 오류 HTTP {status} {url}")


def login(origin, user, password):
    opener, cookies = client()
    status, _, html = send(opener, origin + LOGIN)
    check(status == 200, f"로그인 화면 HTTP {status}")
    fields = {name: value for name, value in Form(html).fields.items() if value}
    fields.update(user_id=user, pw=password, isa_dm="Y", p_bds_kidb=secrets.token_hex(12))
    status, headers, text = send(opener, origin + LOGIN + "/process",
                                 urllib.parse.urlencode(fields).encode(),
                                 {"Content-Type": "application/x-www-form-urlencoded"})
    return opener, cookies, (status, headers, text)


def protected_read(origin, opener, cookies, expected):
    headers = {"Content-Type": "application/json"}
    for cookie in cookies:
        if cookie.name == "XSRF-TOKEN":
            headers["X-XSRF-TOKEN"] = urllib.parse.unquote(cookie.value)
    status, _, text = send(opener, origin + "/graphql", json.dumps({"query": QUERY}).encode(), headers)
    data = json.loads(text) if status == 200 and text.startswith("{") else {}
    total = (((data.get("data") or {}).get("hrUser") or {}).get("listWithPage") or {}).get("totalCount")
    if expected:
        check(status == 200 and isinstance(total, int) and total > 0 and not data.get("errors"),
              f"HR 조회 실패 HTTP {status}, GraphQL 결과 {data}")
    else:
        check(total is None and (status in (302, 303, 401, 403) or data.get("errors")),
              f"보호된 데이터가 노출됐거나 예상하지 못한 HTTP {status}")


def csrf_headers(origin, opener, content_type):
    status, _, html = send(opener, origin + "/adm")
    check(status == 200, f"CSRF를 공급하는 관리자 화면 요청 실패 HTTP {status}")
    meta = Form(html).meta
    header = meta.get("_csrf_header")
    token = meta.get("_csrf")
    check(header and token, "관리자 화면의 CSRF 토큰이 누락됐다")
    return {"Content-Type": content_type, header: token}


def logout(origin, opener, scope=None):
    headers = csrf_headers(origin, opener, "application/x-www-form-urlencoded")
    body = urllib.parse.urlencode({"scope": scope} if scope else {}).encode()
    status, _, _ = send(opener, origin + "/adm/logout", body, headers)
    check(status in (302, 303), f"로그아웃 요청 실패 HTTP {status}")


def protected_page_denied(origin, opener):
    status, headers, _ = send(opener, origin + "/adm")
    target = urllib.parse.urlparse(headers.get("Location", "")).path
    check(status in (401, 403) or (status in (302, 303) and target == LOGIN),
          f"기존 세션으로 보호 페이지 요청이 허용됐다 HTTP {status} {target}")


def check_logout_scopes(origin, secret):
    first, first_cookies, _ = login(origin, "bandisso", secret)
    second, second_cookies, _ = login(origin, "bandisso", secret)
    protected_read(origin, first, first_cookies, expected=True)
    protected_read(origin, second, second_cookies, expected=True)
    logout(origin, first)
    protected_page_denied(origin, first)
    protected_read(origin, second, second_cookies, expected=True)
    first, first_cookies, _ = login(origin, "bandisso", secret)
    protected_read(origin, first, first_cookies, expected=True)
    logout(origin, first, "all")
    protected_page_denied(origin, first)
    protected_page_denied(origin, second)


def check_hr_deactivation(origin, secret):
    first, first_cookies, _ = login(origin, "bandisso", secret)
    second, second_cookies, _ = login(origin, "bandisso", secret)
    protected_read(origin, first, first_cookies, expected=True)
    protected_read(origin, second, second_cookies, expected=True)
    headers = csrf_headers(origin, first, "application/json")
    request = {
        "query": "mutation ($input: HrUserInput!) { hrUser { edit(input: $input) { userStatus } } }",
        "variables": {"input": {
            "oid": "sysuseroid", "userId": "bandisso", "userStatus": "OUT", "userName": "Bandisnc",
        }},
    }
    status, _, reply = send(first, origin + "/graphql", json.dumps(request).encode(), headers)
    result = json.loads(reply)
    updated = (((result.get("data") or {}).get("hrUser") or {}).get("edit") or {}).get("userStatus")
    check(status == 200 and updated == "OUT" and not result.get("errors"), f"퇴직 처리 실패 HTTP {status} {result}")
    protected_page_denied(origin, first)
    protected_page_denied(origin, second)
    _, _, (status, headers, _) = login(origin, "bandisso", secret)
    check(urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") != "/adm",
          f"퇴직 계정 재로그인이 허용됐다 HTTP {status}")


def fixture(directory):
    # 검증 전용 비밀번호는 로그나 파일에 평문으로 남기지 않는다.
    secret = secrets.token_urlsafe(20)
    salt = secrets.token_hex(16)
    encoded = hashlib.sha512((salt + secret).encode()).hexdigest()
    fixture_file = directory / "test-fixture.sql"
    fixture_file.write_text(
        "UPDATE now_login_user_info SET password_salt='" + salt + "', pass_word='" + encoded
        + "', pass_changed_time=4102441199000 WHERE user_id IN ('bandisso', 'test', 'bskim', 'kimbs', 'ryusc', 'msleegamin', 'island0413');\n"
        "INSERT INTO now_login_user_info (oid, comp_oid, user_id, password_salt, pass_word, pass_changed_time, "
        "login_status, locked_yn, two_factor_yn, item_status, login_start_time, login_end_time, hr_linked_yn) "
        "SELECT 'standalone-oid276', comp_oid, 'standalone276', password_salt, pass_word, pass_changed_time, "
        "login_status, locked_yn, two_factor_yn, item_status, 0, 0, 'N' FROM now_login_user_info WHERE user_id='bandisso';\n"
        "INSERT INTO now_login_user_info (oid, comp_oid, user_id, password_salt, pass_word, pass_changed_time, "
        "login_status, locked_yn, two_factor_yn, item_status, login_start_time, login_end_time) "
        "SELECT 'orphaned-oid276', comp_oid, 'orphaned276', password_salt, pass_word, pass_changed_time, "
        "login_status, locked_yn, two_factor_yn, item_status, 0, 0 FROM now_login_user_info WHERE user_id='bandisso';\n"
        "UPDATE now_login_user_info SET locked_yn='Y' WHERE user_id='test';\n"
        "UPDATE now_login_user_info SET login_status='OUT' WHERE user_id='kimbs';\n"
        "UPDATE now_login_user_info SET user_id='missinghr273' WHERE user_id='ryusc';\n"
        "UPDATE now_hr_user SET user_division='EMPLOYEE' WHERE user_id='bandisso';\n"
        "UPDATE now_hr_user SET user_status='LEAVE', item_status='DISABLED' WHERE user_id='msleegamin';\n"
        "UPDATE now_hr_user SET user_status='OUT', item_status='DISABLED' WHERE user_id='island0413';\n"
        "DELETE FROM now_am_role_subject WHERE subject_type='GROUP' OR subject_oid='useroid0001';\n"
        "DELETE FROM now_am_perm_subject WHERE subject_type IN ('GROUP', 'ATTR') OR subject_oid='useroid0001';\n",
        encoding="ascii")
    return secret, fixture_file


def await_origin(process, log):
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        text = log.read_text(encoding="utf-8", errors="replace")
        if process.poll() is not None:
            break
        ports = re.findall(r"Tomcat started on port (\d+)", text)
        if ports:
            return "http://127.0.0.1:" + ports[-1]
        time.sleep(0.25)
    raise AssertionError("서버 기동 실패: " + "\n".join(text.splitlines()[-20:]))


def measured_hr_read(origin, session, body):
    opener, headers = session
    status, _, text = send(opener, origin + "/graphql", body, headers)
    check(status == 200, f"측정 요청 HTTP {status}")
    result = json.loads(text)
    check(not result.get("errors"), "조회 중 GraphQL 오류")
    return result["data"]["hrUser"]


def check_hr_rows(result, operation, total):
    if operation == "get":
        row = result["get"]
        check(row["oid"] == "sysuseroid" and row["userId"] == "bandisso" and row["userName"],
              "단건 조회의 OID 또는 사용자 정보 불일치")
    else:
        page = result["listWithPage"]
        rows = page["list"]
        check(page["totalCount"] == total and len(rows) == 20, "목록 건수 불일치")
        check(all(row["oid"] and row["userId"] and row["userName"] for row in rows)
              and len({row["oid"] for row in rows}) == 20, "목록의 사용자 누락 또는 중복")


def measure_hr(origin, secret):
    # 기본 계정의 중복 로그인 한도 2개를 유지한다. 각 세션은 두 개의 독립 HTTP 클라이언트가 사용한다.
    check(urllib.parse.urlparse(origin).hostname == "127.0.0.1", "로컬 임시 서버만 측정할 수 있다")
    sessions = []
    for _ in range(2):
        opener, cookies, (status, _, _) = login(origin, "bandisso", secret)
        check(status in (302, 303), f"측정용 로그인 실패 HTTP {status}")
        headers = csrf_headers(origin, opener, "application/json")
        second, jar = client()
        for cookie in cookies:
            jar.set_cookie(copy.copy(cookie))
        sessions.extend([(opener, headers), (second, headers)])

    def request(fields):
        return json.dumps({"query": "query { hrUser { " + fields + " } }"}).encode()

    total = measured_hr_read(origin, sessions[0], request("countAll"))["countAll"]
    check(type(total) is int and total >= 20, "측정용 HR 사용자가 20명 미만이다")
    queries = {
        "get": request('get(oid:"sysuseroid"){ oid userId userName }'),
        "listWithPage": request("listWithPage(searchParam:{needPage:true,page:0,size:20})"
                                "{ totalCount list { oid userId userName } }"),
    }
    print(f"HR H2 loopback total={total} warmup_per_client=10 samples_per_case=120")
    for operation, body in queries.items():
        for clients in (1, 4):
            barrier = threading.Barrier(clients, timeout=30)

            def worker(session):
                for _ in range(10):
                    check_hr_rows(measured_hr_read(origin, session, body), operation, total)
                barrier.wait()
                start = time.perf_counter_ns()
                durations = []
                errors = 0
                for _ in range(120 // clients):
                    then = time.perf_counter_ns()
                    try:
                        result = measured_hr_read(origin, session, body)
                        check_hr_rows(result, operation, total)
                    except (AssertionError, ValueError, TypeError, KeyError, OSError):
                        errors += 1
                    durations.append(time.perf_counter_ns() - then)
                return start, time.perf_counter_ns(), durations, errors

            with ThreadPoolExecutor(max_workers=clients) as pool:
                samples = list(pool.map(worker, sessions[:clients]))
            elapsed = (max(row[1] for row in samples) - min(row[0] for row in samples)) / 1e9
            times = sorted(value for row in samples for value in row[2])
            failures = sum(row[3] for row in samples)
            p95 = times[math.ceil(0.95 * len(times)) - 1] / 1e6
            tps = (len(times) - failures) / elapsed
            print(f"HR {operation} clients={clients} sessions={min(clients, 2)} requests={len(times)} errors={failures} "
                  f"p95_ms={p95:.2f} tps={tps:.2f}", flush=True)
            check(len(times) == 120 and not failures, f"측정 실패 {operation} 동시 {clients}개")


def configure_access(fixture_file):
    # bskim과 관리자에게 같은 역할을 부여하고 관리자 홈과 HR 화면 권한을 분리해 HR에만 개인 거부를 추가한다.
    with fixture_file.open("a", encoding="ascii") as out:
        out.write("""
UPDATE now_am_resource SET perm_hash_oid='perm_hash_0002' WHERE oid='res_menu_0031';
UPDATE now_hr_user SET user_division='CONTRACTOR' WHERE oid='testoid';
INSERT INTO now_am_role_subject
(oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,insert_user,insert_time,update_user,update_time)
VALUES ('access15role','roleoid0001','USER','useroid0001','reader',0,4102441199000,'sysuseroid',1,'sysuseroid',1);
INSERT INTO now_am_perm_subject
(oid,perm_oid,subject_type,effect_type,subject_oid,subject_name,cascade_yn,cond_count,start_time,end_time,
insert_user,insert_time,update_user,update_time)
VALUES ('access15deny','permoid0003','USER','DENY','useroid0001','reader','N',0,0,4102441199000,
'sysuseroid',1,'sysuseroid',1);
""")


def check_access(origin, secret, allowed, denied, directory):
    # GraphQL 동일 기능은 protected_read에서 각각 허용과 차단을 검증한다.
    for opener, expected in ((allowed, 200), (denied, 403)):
        headers = csrf_headers(origin, opener, "application/x-www-form-urlencoded")
        request_id = "access15-" + secrets.token_hex(12)
        headers["X-Request-ID"] = request_id
        status, _, _ = send(opener, origin + "/adm/api/a2ui/pageinfo", b"path=%2Fadm%2Fhr-user", headers)
        if expected == 403:
            record = request_id + " POST /adm/api/a2ui/pageinfo 403"
            files = (directory / "trace").glob("*.log")
            check(any(record in f.read_text(encoding="utf-8") for f in files), "거부 요청 로그 누락")
            print("PASS 요청 추적 " + record)
        check(status == expected, f"HR 화면 권한 기대 {expected}, 실제 {status}")
    # 잠긴 계정을 휴직 후 복귀시켜도 별도 로그인 잠금은 유지돼야 한다.
    for state in ("LEAVE", "ACTIVE"):
        request = {
            "query": "mutation ($input: HrUserInput!) { hrUser { edit(input: $input) { userStatus } } }",
            "variables": {"input": {"oid": "testoid", "userId": "test", "userStatus": state, "userName": "Test"}},
        }
        status, _, reply = send(allowed, origin + "/graphql", json.dumps(request).encode(),
                                csrf_headers(origin, allowed, "application/json"))
        result = json.loads(reply)
        updated = (((result.get("data") or {}).get("hrUser") or {}).get("edit") or {}).get("userStatus")
        check(status == 200 and updated == state and not result.get("errors"),
              f"잠금 대상 HR 상태 변경 실패 {state} HTTP {status} {result}")
    locked, cookies, (status, headers, _) = login(origin, "test", secret)
    check(urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") != "/adm",
          f"복직 직후 잠금 계정 로그인 허용 HTTP {status}")
    protected_read(origin, locked, cookies, expected=False)
    print("PASS 동일 역할의 개인 거부 우선 적용, HR 화면·직접 API 차단, 복직 후 잠금 유지")


def verify(jar, minimal, java, measure=False, access=False):
    locations = assembly(jar, minimal)
    with tempfile.TemporaryDirectory(prefix="now-hr-server-") as temp:
        directory = Path(temp)
        secret, fixture_file = fixture(directory)
        locations.append(fixture_file.as_uri())
        log = directory / "server.log"
        command = [
            java, "-jar", str(jar.resolve()), "--server.address=127.0.0.1", "--server.port=0",
            "--custapp.extprop.path=" + (directory / "isolated.properties").as_uri(),
            "--spring.profiles.active=test", "--spring.h2.console.enabled=false",
            "--logging.level.org.springframework.graphql=INFO",
            "--spring.jpa.properties.hibernate.show_sql=false",
            "--spring.sql.init.data-locations=" + ",".join(locations),
        ]
        if access:
            configure_access(fixture_file)
            command.extend(["--server.tomcat.accesslog.enabled=true", "--server.tomcat.accesslog.buffered=false",
                            "--server.tomcat.accesslog.directory=" + str(directory / "trace"),
                            "--server.tomcat.accesslog.pattern=%{X-Request-ID}i %m %U %s"])
            command.append("--ssx.gql.access.HrUserQuery.listWithPage.resource=/adm/hr-user")
        if measure:
            url = "jdbc:h2:mem:nowone_db;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;NON_KEYWORDS=VALUE"
            command.extend(["--spring.datasource.url=" + url, "--spring.datasource.hikari.jdbc-url=" + url])
        with log.open("w", encoding="utf-8") as output:
            process = subprocess.Popen(command, cwd=directory, stdout=output, stderr=subprocess.STDOUT)
            try:
                origin = await_origin(process, log)
                anonymous, anonymous_cookies = client()
                protected_read(origin, anonymous, anonymous_cookies, expected=False)
                allowed, cookies, (status, headers, reply) = login(origin, "bandisso", secret)
                check(status in (302, 303) and urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") == "/adm",
                      f"기본 계정 로그인 실패 HTTP {status}, 리다이렉트 {headers.get('Location')}")
                protected_read(origin, allowed, cookies, expected=True)
                unprivileged, cookies, (status, headers, _) = login(origin, "bskim", secret)
                check(status in (302, 303) and urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") == "/adm",
                      "권한이 없는 계정도 인증은 성공해야 한다")
                protected_read(origin, unprivileged, cookies, expected=False)
                standalone, cookies, (status, headers, _) = login(origin, "standalone276", secret)
                check(status in (302, 303) and urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") == "/adm",
                      "독립 시스템 계정의 로그인 실패")
                protected_read(origin, standalone, cookies, expected=False)
                rejected = (
                    ("bandisso", secret + "!"), ("test", secret), ("kimbs", secret), ("missinghr273", secret),
                    ("msleegamin", secret), ("island0413", secret), ("orphaned276", secret),
                )
                for user, password in rejected:
                    denied, cookies, (status, headers, _) = login(origin, user, password)
                    check(urllib.parse.urlparse(headers.get("Location", "")).path.rstrip("/") != "/adm",
                          f"거부 대상 계정에 로그인 성공 {user}")
                    protected_read(origin, denied, cookies, expected=False)
                status, _, login_page = send(anonymous, origin + LOGIN)
                check(status == 200, f"로그인 화면 HTTP {status}")
                status, _, admin_page = send(allowed, origin + "/adm")
                check(status == 200, f"관리자 화면 HTTP {status}")
                if minimal:
                    check("/adm/cms-" not in admin_page, "CMS 메뉴가 최소 관리자 화면에 남아 있다")
                    query = "{shareConfig {definitions {key owner group}}}"
                    status, _, text = send(allowed, origin + "/graphql", json.dumps({"query": query}).encode(),
                                           csrf_headers(origin, allowed, "application/json"))
                    result = json.loads(text) if status == 200 and text.startswith("{") else {}
                    definitions = ((result.get("data") or {}).get("shareConfig") or {}).get("definitions") or []
                    check(not result.get("errors") and any(item["key"] == "ssx.default.grid.page-size" for item in definitions),
                          f"최소 관리자 기본 설정 조회 오류 HTTP {status}")
                    check(all(not item["key"].startswith("ssx.cms.") and
                              not item["owner"].lower().startswith("cms") and item["group"].lower() != "cms"
                              for item in definitions), "최소 관리자 설정 응답에 CMS 설정이 남아 있다")
                browser_assets(origin, anonymous, allowed, login_page, admin_page)
                if measure:
                    measure_hr(origin, secret)
                if access:
                    check_access(origin, secret, allowed, unprivileged, directory)
                check_logout_scopes(origin, secret)
                check_hr_deactivation(origin, secret)
                print("PASS 기본 계정 로그인과 HR 조회, 독립 계정 인증, 기존 접근 거부 10종, 현재·전체 로그아웃과 퇴직 후 접속 차단")
            except AssertionError:
                for line in log.read_text(encoding="utf-8", errors="replace").splitlines():
                    if re.search(r"Caused by:|Exception:| ERROR ", line):
                        print(line)
                raise
            finally:
                process.terminate()
                try:
                    process.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    parser.add_argument("--edition", choices=("minimal", "admin"), default="minimal")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--access-regression", action="store_true", help="AC-04 개인별 거부와 복직 후 잠금 검증")
    mode.add_argument("--assembly-only", action="store_true")
    mode.add_argument("--measure", action="store_true", help="격리 H2에서 HR 단건·20건 목록을 동시 1·4개로 측정")
    parser.add_argument("--java", default="java")
    args = parser.parse_args()
    if args.assembly_only:
        assembly(args.jar, args.edition == "minimal")
        print("PASS 실행 JAR 조립")
    else:
        verify(args.jar, args.edition == "minimal", args.java, args.measure, args.access_regression)


if __name__ == "__main__":
    main()
