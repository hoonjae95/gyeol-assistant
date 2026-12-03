#!/usr/bin/env bash
# 샘플 약관·FAQ를 운영자 API로 업로드한다. 업로드 후 인덱싱 워커가 비동기로 처리한다(수 초~수십 초).
#
# 사용: ADMIN_PASSWORD=... ./scripts/seed-sample-docs.sh
#   API_BASE       기본 http://localhost:8080   (compose의 프론트 경유면 http://localhost:8081)
#   ADMIN_USERNAME 기본 admin
#
# 문서 제목은 eval/questions.yaml의 documents와 같아야 평가가 맞게 채점된다.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
API_BASE="${API_BASE:-http://localhost:8080}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
WAIT_SECONDS="${WAIT_SECONDS:-180}"

if [[ -z "${ADMIN_PASSWORD:-}" ]]; then
	echo "ADMIN_PASSWORD 환경변수가 필요합니다. 예: ADMIN_PASSWORD=demo-admin-1234 $0" >&2
	exit 1
fi

# 파일 경로는 저장소 기준 상대 경로로만 쓴다 (Windows용 curl은 /tmp 같은 MSYS 경로를 읽지 못함)
cd "${REPO_ROOT}"

# 로그인 본문·한글 제목은 인자 대신 표준입력(UTF-8)으로 넘긴다 (Windows curl은 인자 한글을 시스템 코드페이지로 보낼 수 있음)
LOGIN_RESPONSE="$(printf '{"username":"%s","password":"%s"}' "${ADMIN_USERNAME}" "${ADMIN_PASSWORD}" |
	curl -sS -X POST "${API_BASE}/api/v1/auth/login" -H 'Content-Type: application/json' --data-binary @-)"
TOKEN="$(printf '%s' "${LOGIN_RESPONSE}" | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')"
if [[ -z "${TOKEN}" ]]; then
	echo "로그인 실패: ${LOGIN_RESPONSE}" >&2
	exit 1
fi

upload() {
	local file="$1" title="$2" type="$3" response
	response="$(printf '%s' "${title}" | curl -sS -X POST "${API_BASE}/api/v1/admin/documents" \
		-H "Authorization: Bearer ${TOKEN}" \
		-F "title=<-;type=text/plain;charset=UTF-8" -F "docType=${type}" -F "file=@${file};type=text/markdown")"
	if ! grep -q '"success":true' <<<"${response}"; then
		echo "업로드 실패 (${title}): ${response}" >&2
		exit 1
	fi
	echo "업로드: ${title} (${type})"
}

upload sample-docs/hangyeol-health-terms.md "한결 든든건강보험 약관" TERMS
upload sample-docs/hangyeol-faq.md "한결생명 자주 묻는 질문" FAQ

echo "인덱싱 대기 (최대 ${WAIT_SECONDS}초)..."
for ((elapsed = 0; elapsed < WAIT_SECONDS; elapsed += 3)); do
	LIST="$(curl -sS "${API_BASE}/api/v1/admin/documents" -H "Authorization: Bearer ${TOKEN}")"
	if ! grep -qE '"status":"(PENDING|PROCESSING)"' <<<"${LIST}"; then
		if grep -q '"status":"FAILED"' <<<"${LIST}"; then
			echo "인덱싱 실패 문서가 있습니다. 운영자 화면에서 실패 사유를 확인하세요." >&2
			exit 1
		fi
		echo "인덱싱 완료"
		exit 0
	fi
	sleep 3
done
echo "인덱싱이 ${WAIT_SECONDS}초 안에 끝나지 않았습니다." >&2
exit 1
