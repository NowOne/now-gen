"""두 기본 실행 JAR과 시험 조립을 비교한다. 빌드 및 브라우저 시험은 docs/guide/run.md를 따른다."""
from hashlib import sha256
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
HOSTS = {"chat": "chat/ChatApplication", "chat-host": "desk/DeskApplication"}
PARTS = {"ui", "starter", "application", "api", "persistence-jpa", "web"}
TEST_ONLY = {"ChatProbe", "ResumeLogin", "DirectDelivery", "ExtraCard"}


def verify(ok, message):
    if not ok:
        raise ValueError(message)


def inspect(host, entry):
    libs = ROOT / "solutions" / host / "build" / "libs"
    jars = [jar for jar in libs.glob(f"now-{host}-*.jar") if not jar.name.endswith(("-plain.jar", "-probe.jar"))]
    verify(len(jars) == 1, f"{host} 실행 JAR을 한 개 준비하세요.")
    with ZipFile(jars[0]) as jar:
        files = {path for path in jar.namelist() if not path.endswith("/")}
        own = {n.removeprefix("BOOT-INF/classes/") for n in files if n.startswith("BOOT-INF/classes/")}
        verify(own == {"application.properties", f"com/nowone/solutions/{entry}.class"}, str(own))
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
                    verify({"static/index.html", "static/chat.js", "static/card.js", "static/chat.css"}
                           <= set(component.namelist()), "채팅 리소스 누락")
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
