.PHONY: help secrets

help: ## 사용할 수 있는 명령 보기
	@grep -E '^[a-zA-Z_-]+:.*## ' $(MAKEFILE_LIST) | awk -F ':.*## ' '{ printf "  make %-10s %s\n", $$1, $$2 }'

secrets: ## AWS Secrets Manager(poppang/prod/aos)에서 키를 받아 local.properties에 넣기
	@./scripts/fetch-secrets.sh
