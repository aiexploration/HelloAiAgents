# Day-to-day commands for the local Prepwise stack (SCRUM-31). Run `make` to list them.
COMPOSE ?= docker compose

.DEFAULT_GOAL := help
.PHONY: help up down update logs backup restore

help: ## List the targets
	@awk 'BEGIN { FS = ":.*## " } /^[a-z]+:.*## / { printf "  make %-8s %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

up: ## Build and start everything, wait until healthy
	@mkdir -p backups
	$(COMPOSE) up -d --build --wait

down: ## Stop everything (data stays in the pgdata volume)
	$(COMPOSE) down

# The images come from GHCR once SCRUM-30 publishes them; until then use `make up`.
update: ## Pull the latest images and restart
	$(COMPOSE) pull
	$(COMPOSE) up -d --wait

logs: ## Follow the logs of every service
	$(COMPOSE) logs -f --tail=200

backup: ## Dump the database into ./backups now
	$(COMPOSE) exec -T backup /scripts/backup.sh once

# Saves the current data first, then wipes the public schema and loads the dump in ONE transaction,
# so tables created after the dump (newer Flyway migrations) are gone too and Flyway re-runs them.
# The dump is converted to SQL before anything is touched; if any step fails nothing is changed.
restore: ## Replace the database with a dump: make restore FILE=backups/<name>.dump CONFIRM=yes
	@test -n "$(FILE)" || { echo "usage: make restore FILE=backups/<name>.dump CONFIRM=yes" >&2; exit 1; }
	@test -f "$(FILE)" || { echo "no such file: $(FILE)" >&2; exit 1; }
	@test "$(CONFIRM)" = yes || { echo "this replaces all current data with $(FILE); add CONFIRM=yes to go ahead" >&2; exit 1; }
	@set -e; sql=$$(mktemp); trap 'rm -f "$$sql"' EXIT; \
	printf 'DROP SCHEMA public CASCADE;\nCREATE SCHEMA public;\n' > "$$sql"; \
	$(COMPOSE) exec -T db pg_restore --no-owner -f - < "$(FILE)" >> "$$sql"; \
	echo "saving the current data first"; \
	$(COMPOSE) exec -T backup /scripts/backup.sh once; \
	$(COMPOSE) stop backend; \
	status=0; \
	$(COMPOSE) exec -T db psql -U prepwise -d prepwise -v ON_ERROR_STOP=1 --single-transaction -q \
		< "$$sql" || status=$$?; \
	$(COMPOSE) up -d --wait backend; \
	exit $$status
