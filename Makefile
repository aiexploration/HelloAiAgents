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

# Runs in one transaction: if pg_restore fails the database is unchanged and the backend restarts.
restore: ## Replace the database with a dump: make restore FILE=backups/<name>.dump CONFIRM=yes
	@test -n "$(FILE)" || { echo "usage: make restore FILE=backups/<name>.dump CONFIRM=yes" >&2; exit 1; }
	@test -f "$(FILE)" || { echo "no such file: $(FILE)" >&2; exit 1; }
	@test "$(CONFIRM)" = yes || { echo "this replaces all current data with $(FILE); add CONFIRM=yes to go ahead" >&2; exit 1; }
	$(COMPOSE) stop backend
	$(COMPOSE) exec -T db pg_restore --clean --if-exists --no-owner --single-transaction \
		-U prepwise -d prepwise < "$(FILE)" || { $(COMPOSE) up -d --wait backend; exit 1; }
	$(COMPOSE) up -d --wait backend
