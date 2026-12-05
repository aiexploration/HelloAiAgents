#!/bin/sh
# Postgres backups for Prepwise (SCRUM-31). Runs in the `backup` service (postgres:17-alpine).
#
#   backup.sh once    dump the database now, then prune
#   backup.sh prune   delete dumps older than BACKUP_RETENTION_DAYS days
#   backup.sh daemon  run `once` every day at BACKUP_TIME (HH:MM, container time zone)
#
# The connection comes from the libpq variables PGHOST, PGUSER, PGDATABASE and PGPASSWORD.
# Never print them: logs contain file names and sizes only.
set -eu

BACKUP_DIR=${BACKUP_DIR:-/backups}
BACKUP_TIME=${BACKUP_TIME:-02:00}
BACKUP_RETENTION_DAYS=${BACKUP_RETENTION_DAYS:-14}

log() {
	printf '%s backup: %s\n' "$(date '+%Y-%m-%dT%H:%M:%S%z')" "$*"
}

fail() {
	log "error: $*" >&2
	exit 1
}

case $BACKUP_RETENTION_DAYS in
	'' | *[!0-9]*) fail "BACKUP_RETENTION_DAYS must be a whole number of days" ;;
esac
case $BACKUP_TIME in
	[01][0-9]:[0-5][0-9] | 2[0-3]:[0-5][0-9]) ;;
	*) fail "BACKUP_TIME must be HH:MM (24-hour)" ;;
esac

# Written explicitly rather than relying on `set -e`, because `daemon` calls it in an `||` list,
# where `set -e` is ignored and a failed pg_dump would otherwise still be renamed into place.
once() {
	mkdir -p "$BACKUP_DIR" || return 1
	target="$BACKUP_DIR/prepwise-$(date +%Y%m%d-%H%M%S).dump"
	# The temporary name never matches prepwise-*.dump, so a half-written dump is never kept or restored.
	tmp=$(mktemp "$BACKUP_DIR/.partial.XXXXXX") || return 1
	if ! pg_dump --format=custom --file="$tmp"; then
		rm -f "$tmp"
		log "error: pg_dump failed, no backup written" >&2
		return 1
	fi
	mv "$tmp" "$target" || return 1
	log "wrote $(basename "$target") ($(du -h "$target" | cut -f 1))"
	prune
}

prune() {
	# find -mtime counts whole 24-hour periods since the last change, rounding down, and +N means
	# "more than N". So with N=14 a dump 14 days and 23 hours old (14 whole days) is kept, and
	# one at least 15 days old is deleted.
	find "$BACKUP_DIR" -maxdepth 1 -type f -name 'prepwise-*.dump' \
		-mtime +"$BACKUP_RETENTION_DAYS" -print | while IFS= read -r old; do
		rm -f "$old" && log "pruned $(basename "$old")"
	done
	# Leftovers of a dump interrupted by a container stop.
	find "$BACKUP_DIR" -maxdepth 1 -type f -name '.partial.*' -mtime +0 -exec rm -f {} +
}

has_dump_for() {
	for dump in "$BACKUP_DIR"/prepwise-"$1"-*.dump; do
		[ -e "$dump" ] && return 0
	done
	return 1
}

daemon() {
	log "daily backup at $BACKUP_TIME ($(date +%Z)), keeping $BACKUP_RETENTION_DAYS days"
	last_day=
	while :; do
		stamp=$(date '+%Y%m%d %H:%M')
		today=${stamp% *}
		now=${stamp#* }
		# At or after BACKUP_TIME (compared as HHMM numbers) with no dump for today yet, so a night
		# missed while the Mac slept or the container was down is made up when it is running again.
		# One attempt per day: a failure is retried tomorrow, not every minute.
		if [ "$today" != "$last_day" ] && [ "$(echo "$now" | tr -d :)" -ge "$(echo "$BACKUP_TIME" | tr -d :)" ]; then
			last_day=$today
			if ! has_dump_for "$today"; then
				once || log "error: backup failed, retrying tomorrow" >&2
			fi
		fi
		# Wake at the start of the next minute so no minute is skipped through drift.
		seconds=$(date +%S)
		sleep $((60 - ${seconds#0}))
	done
}

case ${1:-} in
	once) once ;;
	prune) prune ;;
	daemon) daemon ;;
	*) fail "usage: $0 once|prune|daemon" ;;
esac
