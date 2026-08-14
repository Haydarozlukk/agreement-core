# Deployment runbook

This covers running Agreement Core (backend + frontend + Postgres) on a server you already have.
Provisioning that server — a VPS account, a domain, DNS — is a step only you can do; this document
picks up once you have both.

## Prerequisites

- A Linux VPS (1 vCPU / 1–2 GB RAM is enough to start) with Docker and the Docker Compose plugin
  installed.
- A domain name with an `A`/`AAAA` record pointed at the VPS's public IP. Caddy (the reverse proxy
  in `docker-compose.prod.yml`) uses this to obtain and renew a Let's Encrypt certificate
  automatically — no manual certbot setup.
- Outbound/inbound access on ports 80 and 443.

## First deploy

```bash
git clone <this repository> agreement-core
cd agreement-core
cp .env.example .env
# Edit .env: set DB_PASSWORD, JWT_SECRET, ADMIN_BOOTSTRAP_USERNAME/PASSWORD, SITE_ADDRESS, ACME_EMAIL.
# JWT_SECRET: openssl rand -base64 48
# Stripe checkout is optional — leave STRIPE_SECRET_KEY blank to skip it for now; see docs/stripe-sandbox.md.

docker compose -f docker-compose.prod.yml --env-file .env up -d --build
```

Caddy will request a certificate for `SITE_ADDRESS` on first request; the site is reachable at
`https://<SITE_ADDRESS>` once DNS has propagated. The backend runs its Flyway migrations
automatically on startup, and the first `ADMIN` account is created from `ADMIN_BOOTSTRAP_*` if the
`user_accounts` table is empty — check `docker compose logs backend` for the bootstrap confirmation.

## Updating

```bash
git pull
docker compose -f docker-compose.prod.yml --env-file .env up -d --build
```

This rebuilds only the images whose source changed and restarts those containers; Postgres data is
untouched (it lives in the `agreement-core-postgres` named volume).

## Backups

```bash
# Backup
docker compose -f docker-compose.prod.yml exec postgres \
  pg_dump -U "$DB_USERNAME" agreement_core > backup-$(date +%F).sql

# Restore (into a fresh volume)
cat backup-2026-08-14.sql | docker compose -f docker-compose.prod.yml exec -T postgres \
  psql -U "$DB_USERNAME" agreement_core
```

Automate the backup command on a cron schedule and copy the dump off the VPS (object storage, a
second host — anywhere other than the same disk).

## Rolling back

Named volumes persist independently of containers, so rolling back the application is safe as long
as no Flyway migration in the new version has run that the old version's code doesn't understand:

```bash
git checkout <previous-tag-or-commit>
docker compose -f docker-compose.prod.yml --env-file .env up -d --build
```

A Flyway migration itself (schema change) is not automatically reversible — if one shipped, plan a
compensating migration rather than relying on a code rollback alone.

## Observability

- `GET /actuator/health` is unauthenticated and suitable for an uptime check.
- `docker compose -f docker-compose.prod.yml logs -f backend` for application logs.
- The `audit_log` table records every mutating request (actor, method, path, status) for
  after-the-fact review — there is no UI for it yet beyond direct SQL.

## What this setup does not do yet

No horizontal scaling (the login rate limiter and JWT design assume a single backend process — see
[ADR 0007](adr/0007-authentication-and-authorization.md)), no managed database failover, no
automated backup scheduling, no log aggregation. These are reasonable next steps once real traffic
justifies them, not prerequisites for a first deploy.
