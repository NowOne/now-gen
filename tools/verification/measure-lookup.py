"""같은 181개 요구의 단건·일괄 조회 결과를 대조하고 경과 시간을 측정한다."""
from pathlib import Path
from statistics import median
import subprocess
import sys
import time

WIKI = Path(__file__).resolve().parents[2] / "docs/now-gen"
sys.path.insert(0, str(WIKI))
import req


def measure(groups):
    start = time.perf_counter()
    data = b"".join(subprocess.check_output([sys.executable, "-B", str(WIKI / "req.py"), *group])
                    for group in groups)
    return time.perf_counter() - start, data


if __name__ == "__main__":
    ids = list(req.load()[0])
    modes = [[(key,) for key in ids], [ids]]
    times = [[], []]
    for run in range(5):
        outputs = []
        for i in (run % 2, 1 - run % 2):
            elapsed, output = measure(modes[i])
            outputs.append(output)
            times[i].append(elapsed)
        if not outputs[0] or outputs[0] != outputs[1]:
            raise SystemExit("단건과 일괄 조회 결과가 다릅니다")
        print(run + 1, len(ids), len(outputs[0]), times[0][-1], times[1][-1], flush=True)
    print("median(s)", *map(median, times))
