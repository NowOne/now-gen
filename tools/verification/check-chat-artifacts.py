"""두 기본 실행 JAR과 시험 조립을 비교한다. 빌드 및 브라우저 시험은 docs/guide/run.md를 따른다."""
from hashlib import sha256
from io import BytesIO
from pathlib import Path
import re
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
HOSTS = {"chat": "chat/ChatApplication", "chat-host": "desk/DeskApplication"}
PARTS = {"ui", "starter", "application", "api", "persistence-jpa", "web"}
TEST_ONLY = {"ChatProbe", "ResumeLogin", "DirectDelivery", "ExtraCard", "PushProbe"}


def verify(ok, message):
    if not ok:
        raise ValueError(message)


def check_ui(component):
    files = {n for n in component.namelist() if n.startswith("static/") and not n.endswith("/")}
    html = component.read("static/index.html").decode()
    assets = re.findall(r'(?:src|href)="([^"]+)"', html)
    verify(len(assets) == 2 and {Path(asset).suffix for asset in assets} == {".css", ".js"},
           "채팅 진입점에 JS와 CSS가 필요합니다.")
    verify(all(re.fullmatch(r"\./assets/[\w-]+-[\w-]{8,}\.(?:js|css)", asset) for asset in assets),
           "채팅 번들은 호스트 경로에 상대적인 Vite 해시 자산이어야 합니다.")
    verify(files == {"static/index.html", "static/chat-push.js", *("static/" + asset[2:] for asset in assets)},
           "채팅 자산 누락 또는 이전 정적 파일 혼입")
    verify('type="module"' in html and 'id="root"' in html, "채팅 모듈 진입점 누락")


def inspect(host, entry):
    libs = ROOT / "solutions" / host / "build" / "libs"
    jars = [jar for jar in libs.glob(f"now-{host}-*.jar") if not jar.name.endswith(("-plain.jar", "-probe.jar"))]
    verify(len(jars) == 1, f"{host} 실행 JAR을 한 개 준비하세요.")
    with ZipFile(jars[0]) as jar:
        files = {path for path in jar.namelist() if not path.endswith("/")}
        own = {n.removeprefix("BOOT-INF/classes/") for n in files if n.startswith("BOOT-INF/classes/")}
        expected = {"application.properties", f"com/nowone/solutions/{entry}.class"}
        if host == "chat-host":
            expected.update(f"com/nowone/solutions/desk/notice/{name}.class" for name in
                            ("NoticeAction", "ChatNoticeDraftEntity", "NoticeApproval", "NoticeApproval$Vote", "NoticeApproval$View"))
        verify(own == expected, str(own))
        verify(any(n.startswith("BOOT-INF/lib/now-approval-application-") for n in files) == (host == "chat-host"),
               "업무 호스트 전용 결재 의존성 확인")
        verify(not any(n.startswith("BOOT-INF/lib/now-cm-webui-") for n in files),
               "채팅 앱에 관리자 WebJar가 포함됐습니다.")
        modules = {n for n in files if n.startswith("BOOT-INF/lib/now-chat-")}
        verify(len(modules) == len(PARTS), str(modules))
        for part in PARTS:
            verify(any(n.startswith(f"BOOT-INF/lib/now-chat-{part}-") for n in modules), part)
        digests = {}
        for path in sorted(modules):
            data = jar.read(path)
            digests[path] = sha256(data).hexdigest()
            with ZipFile(BytesIO(data)) as component:
                for name in component.namelist():
                    verify(Path(name).stem.split("$")[0] not in TEST_ONLY, name)
                    verify(not name.startswith("com/nowone/solutions/"), name)
                if "/now-chat-ui-" in path:
                    check_ui(component)
                    standalone = ROOT / "ui/chat/build/libs" / Path(path).name
                    verify(standalone.read_bytes() == data, "독립 채팅 UI JAR과 호스트 내장본 불일치")
        return digests


if __name__ == "__main__":
    first, second = [inspect(host, entry) for host, entry in HOSTS.items()]
    verify(first == second, "실행 앱 간 채팅 의존성 또는 리소스 차이")
    probe, = (ROOT / "solutions" / "chat-host" / "build" / "libs").glob("now-chat-host-*-probe.jar")
    with ZipFile(probe) as jar:
        probe_libs = {n: sha256(jar.read(n)).hexdigest() for n in jar.namelist()
                      if n.startswith("BOOT-INF/lib/now-chat-")}
        verify(probe_libs == first, "계측용 JAR의 채팅 라이브러리가 기본 앱과 다릅니다.")
        verify(TEST_ONLY <= {Path(n).stem for n in jar.namelist()}, "시험 클래스 누락")
    for module, digest in first.items():
        print(module, digest)
