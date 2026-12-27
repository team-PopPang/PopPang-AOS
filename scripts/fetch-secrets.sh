#!/usr/bin/env bash
# AWS Secrets Manager의 poppang/prod/aos 값을 local.properties에 넣는다.
# - 값은 화면에 출력하지 않는다.
# - AWS에 없는 줄(sdk.dir, API 경로 덮어쓰기 등)은 그대로 둔다.
# - 예전 키 이름(KAKAO_KEY 등)은 새 이름으로 바뀌었으므로 지운다.
# 사용법: make secrets  (또는 scripts/fetch-secrets.sh [대상 파일])
set -euo pipefail

SECRET_ID="${SECRET_ID:-poppang/prod/aos}"
REGION="${AWS_REGION:-ap-northeast-2}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="${1:-$ROOT/local.properties}"
OLD_KEYS="KAKAO_KEY GOOGLE_KEY ADMOB_KEY ADMOB_NATIVE_KEY NAVER_MAP_KEY"

command -v aws >/dev/null 2>&1 || { echo "AWS CLI가 없습니다. 'brew install awscli' 후 'aws login'으로 로그인해 주세요." >&2; exit 1; }
command -v jq >/dev/null 2>&1 || { echo "jq가 없습니다. 'brew install jq'로 설치해 주세요." >&2; exit 1; }

umask 077
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

if ! aws secretsmanager get-secret-value --secret-id "$SECRET_ID" --region "$REGION" \
    --query SecretString --output text > "$WORK/secret.json"; then
    echo "$SECRET_ID 를 읽지 못했습니다. 'aws login'으로 로그인했는지, 이 시크릿을 읽을 권한이 있는지 확인해 주세요." >&2
    exit 1
fi

# 키와 값을 탭으로 나눈 줄로 바꾼다. 줄바꿈이 든 값은 local.properties 한 줄에 담을 수 없어 멈춘다.
jq -e 'type == "object" and all(.[]; type == "string" and (contains("\n") | not))' "$WORK/secret.json" >/dev/null \
    || { echo "$SECRET_ID 의 형식이 예상과 다릅니다 (문자열 값만 든 JSON이어야 합니다)." >&2; exit 1; }
# properties 형식에서 역슬래시는 이스케이프 문자이므로 두 번 쓴다.
jq -r 'to_entries[] | "\(.key)\t\(.value | gsub("\\\\"; "\\\\"))"' "$WORK/secret.json" > "$WORK/values.tsv"

[ -f "$TARGET" ] && SOURCE="$TARGET" || SOURCE=/dev/null
awk -v old_keys="$OLD_KEYS" '
    BEGIN { n = split(old_keys, list, " "); for (i = 1; i <= n; i++) old[list[i]] = 1 }
    NR == FNR {
        tab = index($0, "\t"); key = substr($0, 1, tab - 1)
        value[key] = substr($0, tab + 1); order[++count] = key
        next
    }
    {
        key = $0
        if (key ~ /^[ \t]*[#!]/ || key ~ /^[ \t]*$/) { print; next }
        sub(/^[ \t]+/, "", key); sub(/[ \t]*[=:].*$/, "", key)
        if (key in old) next
        if (key in value) {
            if (!(key in written)) { print key "=" value[key]; written[key] = 1 }
            next
        }
        print
    }
    END {
        for (i = 1; i <= count; i++) if (!(order[i] in written)) print order[i] "=" value[order[i]]
    }
' "$WORK/values.tsv" "$SOURCE" > "$WORK/local.properties"

mv "$WORK/local.properties" "$TARGET"
echo "$TARGET 에 $SECRET_ID 의 키 $(wc -l < "$WORK/values.tsv" | tr -d ' ')개를 넣었습니다: $(cut -f1 "$WORK/values.tsv" | paste -sd, - | sed 's/,/, /g')"
