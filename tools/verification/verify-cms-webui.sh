#!/usr/bin/env bash
#
# CMS 컨트롤러의 SDL을 관리자 화면 등록부 및 Scene·복원 검증 요청과 대조한다.
# 호출의 인자·반환 타입은 CmsGraphqlSchemaTest와 CmsSceneValidationQueryGqlControllerTest에서 확인한다.
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
cd "${ROOT_DIR}" || exit 1

# Windows의 python3 앱 실행 별칭 대신 실제로 실행되는 Python 3을 선택한다.
python_cmd=""
for candidate in python3 python; do
    if "$candidate" -c 'import sys; sys.exit(sys.version_info.major != 3)' >/dev/null 2>&1; then
        python_cmd="$candidate"
        break
    fi
done
if [[ -z "$python_cmd" ]]; then
    echo "CMS WebUI 검증에는 Python 3이 필요합니다." >&2
    exit 1
fi
export PYTHONUTF8=1

# --- 경로 ---
# CMS GraphQL 스키마 위치.
SCHEMA_DIR="components/content/graphql/src/main/resources/graphqlall/cms"

# 스키마는 엔티티별 파일로 관리한다. 파일 단위로 볼 수 있어야 한다.
# 관리 화면의 필수 엔티티 목록이다. 추가 기능의 SDL도 같은 경로에서 검사한다.
REQUIRED_SCHEMA_FILES="cms.board.graphqls
cms.content.graphqls
cms.contentboard.graphqls
cms.contentmediaref.graphqls
cms.contentpubevent.graphqls
cms.contentreview.graphqls
cms.contentrevision.graphqls
cms.contenttaxon.graphqls
cms.previewtoken.graphqls
cms.route.graphqls
cms.scenevalidation.graphqls
cms.taxon.graphqls
cms.webhook.graphqls
cms.webhookevent.graphqls"
FAIL_COUNT=0
PASS_COUNT=0

pass() {
    PASS_COUNT=$((PASS_COUNT + 1))
    echo "  [PASS] $1"
}

fail() {
    FAIL_COUNT=$((FAIL_COUNT + 1))
    echo "  [FAIL] $1"
}

section() {
    echo ""
    echo "=== $1 ==="
}

# GraphQL 스키마에서 Query/Mutation 그룹 타입의 operation 이름을 뽑는다.
# "type CmsContentQuery { get(...): ... }" 형태에서 operation 이름만 추출한다.
schema_ops() {
    "$python_cmd" - "${SCHEMA_DIR}" <<'PY'
import glob, os, re, sys

for path in sorted(glob.glob(os.path.join(sys.argv[1], "*.graphqls"))):
    src = open(path, encoding="utf-8").read()
    for m in re.finditer(r"type\s+(\w*(?:Query|Mutation))\s*\{(.*?)\n\}", src, re.S):
        group, body = m.group(1), m.group(2)
        for line in body.split("\n"):
            # "  get(oid: String!): CmsContent" 형태의 필드만 operation이다.
            fm = re.match(r"\s+(\w+)\s*\(", line)
            if fm:
                print(f"{group}.{fm.group(1)}")
PY
}

schema_types() {
    "$python_cmd" - "${SCHEMA_DIR}" <<'PY'
import glob, os, re, sys

for path in sorted(glob.glob(os.path.join(sys.argv[1], "*.graphqls"))):
    src = open(path, encoding="utf-8").read()
    for m in re.finditer(r"^(?:type|input|enum|interface|union)\s+(\w+)", src, re.M):
        print(m.group(1))
PY
}

schema_root_entries() {
    "$python_cmd" - "${SCHEMA_DIR}" <<'PY'
import glob, os, re, sys

for path in sorted(glob.glob(os.path.join(sys.argv[1], "*.graphqls"))):
    src = open(path, encoding="utf-8").read()
    for m in re.finditer(r"extend type (Query|Mutation)\s*\{(.*?)\n\}", src, re.S):
        root, body = m.group(1), m.group(2)
        for line in body.split("\n"):
            # "  cmsContent: CmsContentQuery" -> 반환 타입을 기록한다.
            fm = re.match(r"\s+(\w+)\s*:\s*(\w+)", line)
            if fm:
                print(f"{root}.{fm.group(2)}")
PY
}

echo "CMS WebUI 정합성 검증"
echo "======================="

# -----------------------------------------------------------------------------
section "1. CMS GraphQL 스키마 파일 구성"

if [ ! -d "${SCHEMA_DIR}" ]; then
    fail "스키마 디렉터리가 없다: ${SCHEMA_DIR}"
else
    pass "스키마 디렉터리가 존재한다: ${SCHEMA_DIR}"
fi

# 각 관리 화면의 엔티티 스키마가 빠지면 실패한다.
missing_files=""
for f in ${REQUIRED_SCHEMA_FILES}; do
    if [ ! -f "${SCHEMA_DIR}/${f}" ]; then
        missing_files="${missing_files} ${f}"
    fi
done

if [ -z "${missing_files}" ]; then
    pass "필수 엔티티 스키마 파일이 모두 존재한다"
else
    fail "누락된 스키마 파일:${missing_files}"
fi

# 과거 단일 스키마와 분할 정의가 동시에 로드되는 경우를 확인한다.
if [ -e "${SCHEMA_DIR}/cms.graphqls" ]; then
    fail "분할 SDL과 함께 단일 cms.graphqls 사본이 존재한다"
fi

if ! stray=$(find components platform solutions adapters ui tools \
    \( -name build -o -name node_modules -o -name .gradle \) -prune -o \
    -type f -path "*/src/main/resources/graphql*/cms*.graphqls" ! -path "${SCHEMA_DIR}/*" -print); then
    fail "스키마 사본 검사 중 소스 경로를 읽지 못했다"
    exit 1
fi
if [ -z "${stray}" ]; then
    pass "CMS 컨트롤러 밖에 스키마 사본이 없다"
else
    fail "CMS 컨트롤러 밖에 스키마 사본이 남아 있다:"
    echo "${stray}" | sed 's/^/        /'
fi

# -----------------------------------------------------------------------------
section "2. SSOT operation · type 정의"

ssot_ops=$(schema_ops | sort -u)
ssot_types=$(schema_types | sort -u)

op_count=$(echo "${ssot_ops}" | grep -c . )
type_count=$(echo "${ssot_types}" | grep -c . )

if [ "${op_count}" -gt 0 ]; then
    pass "SSOT이 operation ${op_count}종을 정의한다"
else
    fail "SSOT에 operation이 없다"
fi

if [ "${type_count}" -gt 0 ]; then
    pass "SSOT이 type ${type_count}종을 정의한다"
else
    fail "SSOT에 type이 없다"
fi

# -----------------------------------------------------------------------------
section "3. 루트 Query/Mutation 진입점"

root_entries=$(schema_root_entries | sort -u)
q_count=$(echo "${root_entries}" | grep -c "^Query\.")
m_count=$(echo "${root_entries}" | grep -c "^Mutation\.")
if [ "${q_count}" -gt 0 ] && [ "${m_count}" -gt 0 ]; then
    pass "루트 진입점 존재 (Query ${q_count}종, Mutation ${m_count}종)"
else
    fail "루트 진입점이 부족하다 (Query ${q_count}종, Mutation ${m_count}종)"
fi

# SSOT의 Query/Mutation 그룹 타입이 모두 루트에 연결되어야 한다.
unlinked=""
for group in $(echo "${ssot_ops}" | cut -d. -f1 | sort -u); do
    case "${group}" in
        *Query) root="Query" ;;
        *Mutation) root="Mutation" ;;
        *) continue ;;
    esac
    if ! echo "${root_entries}" | grep -q "^${root}\.${group}$"; then
        unlinked="${unlinked} ${root}.${group}"
    fi
done

if [ -z "${unlinked}" ]; then
    pass "모든 Query/Mutation 그룹 타입이 루트에 연결되어 있다"
else
    fail "루트에 연결되지 않은 그룹 타입:${unlinked}"
fi

# -----------------------------------------------------------------------------
section "4. 등록된 화면 문서와 Scene·복원 검증 테스트 요청의 루트·작업 연결"

"$python_cmd" - "${SCHEMA_DIR}" <<'PY'
import base64, glob, os, re, subprocess, sys
from pathlib import Path

schema_dir = sys.argv[1]
group_ns = {}
for schema_path in sorted(glob.glob(os.path.join(schema_dir, "*.graphqls"))):
    src = open(schema_path, encoding="utf-8").read()
    for m in re.finditer(r"extend type (Query|Mutation)\s*\{(.*?)\n\}", src, re.S):
        for fm in re.finditer(r"\s+(\w+)\s*:\s*(\w+)", m.group(2)):
            group_ns[fm.group(2)] = (m.group(1).lower(), fm.group(1))

# SSOT의 Query/Mutation operation 전체
ssot_ops = {}
for schema_path in sorted(glob.glob(os.path.join(schema_dir, "*.graphqls"))):
    src = open(schema_path, encoding="utf-8").read()
    for m in re.finditer(r"type\s+(\w*(?:Query|Mutation))\s*\{(.*?)\n\}", src, re.S):
        group, body = m.group(1), m.group(2)
        for line in body.split("\n"):
            fm = re.match(r"\s+(\w+)\s*\(", line)
            if fm:
                ssot_ops.setdefault(group, set()).add(fm.group(1))

# 공통 팩토리가 제공하는 기본 operation은 도메인별 호출 검사에서 제외한다.
DEFAULT_OPS = {
    "get", "list", "listWithPage",
    "add", "edit", "remove",
    "count", "countAll",
}

# 인자·반환 타입은 CmsGraphqlSchemaTest가 같은 문서를 SDL과 대조한다.
exported = subprocess.check_output(["node", "tools/verification/export-cms-queries.cjs"], encoding="utf-8")
documents = {}
for entry in exported.splitlines():
    name, encoded = entry.split("\t", 1)
    documents[name] = base64.b64decode(encoded).decode("utf-8")

# 편집기에서 사용하지 않는 Scene 사전 검증은 컨트롤러 시험의 요청으로 별도로 검사한다.
scene = Path(schema_dir).parents[3] / "test/resources/validate-scene.graphql"
documents["ValidateScene"] = scene.read_text(encoding="utf-8")
# 실제 관리자 브라우저 시험에서 이전 버전 거절과 새 초안 복원을 연속 검증한다.
documents["RestoreCmsRevision"] = Path("tools/verification/test/restore-cms.graphql").read_text(encoding="utf-8")

called = {}
groups = {ns: group for group, ns in group_ns.items()}
for name, query in documents.items():
    group = re.match(r"\s*(query|mutation)\b[^{}]*\{\s*(\w+)\s*\{", query)
    if not group:
        sys.exit(f"  [FAIL] {name}: CMS 루트 그룹을 찾을 수 없다")
    key = group.group(1), group.group(2)
    if key not in groups:
        sys.exit(f"알 수 없는 루트 {name} {key}")
    # 그룹 아래의 직접 호출만 센다. DTO 선택 집합 안의 필드는 제외한다.
    depth = 0
    for token in re.finditer(r"[{}]|(?:\b\w+\s*:\s*)?\b(\w+)\s*(?=[({])", query[group.end():]):
        value = token.group(0)
        if value == "{":
            depth += 1
        elif value == "}":
            if depth == 0:
                break
            depth -= 1
        elif depth == 0:
            if token.group(1) not in ssot_ops[groups[key]]:
                sys.exit(f"등록되지 않은 작업 {name} {token.group(1)}")
            called.setdefault(key, set()).add(token.group(1))

missing = []
for group, ops in sorted(ssot_ops.items()):
    ns = group_ns.get(group)
    if ns is None:
        continue

    covered = called.get(ns, set())

    for op in sorted(ops):
        if op in DEFAULT_OPS:
            continue
        if op not in covered:
            missing.append(f"{group}.{op}")

if missing:
    print("  [FAIL] CMS 화면과 Scene·복원 검증 요청에서 사용되지 않은 도메인 operation:")
    for m in missing:
        print(f"        {m}")
    sys.exit(1)
else:
    print("  [PASS] CMS 화면 쿼리와 Scene·복원 검증 요청의 도메인 operation 대응 확인")
    sys.exit(0)
PY

if [ $? -eq 0 ]; then
    PASS_COUNT=$((PASS_COUNT + 1))
else
    FAIL_COUNT=$((FAIL_COUNT + 1))
fi

# -----------------------------------------------------------------------------
section "5. CMS 메뉴와 화면·필드·회사 숨김 계약"
if node --test --test-name-pattern="CMS 화면 매핑|콘텐츠 저장은" tools/verification/test-cms-page.cjs; then
    pass "CMS 화면 등록과 조회·변경 계약 확인"
else
    fail "CMS 화면 등록 또는 조회·변경 계약 불일치"
fi

echo ""
echo "======================="
echo "PASS: ${PASS_COUNT}  FAIL: ${FAIL_COUNT}"

if [ "${FAIL_COUNT}" -gt 0 ]; then
    exit 1
fi
exit 0
