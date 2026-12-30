# Deploy to AWS (one EC2 server)

The whole application runs on one EC2 server with `docker-compose.prod.yml`: the app, PostgreSQL and Caddy (reverse
proxy, HTTPS). PostgreSQL has no published port, only the app reaches it.

## 1. EC2 server

In the EC2 console, region Europe (Stockholm), **Launch instance**:

| Setting | Value |
|---|---|
| Image | Amazon Linux 2023, architecture **64-bit (Arm)** |
| Instance type | `t4g.small` (2 GiB). Use `t4g.medium` if the server runs out of memory (`docker stats`) |
| Key pair | Create a new one (ED25519, `.pem`) and keep the file safe. Do not commit it |
| SSH | Allow SSH from **My IP**, not from anywhere |
| HTTP, HTTPS | Allow both. Port 80 is also needed to get the HTTPS certificate |
| Storage | 20-30 GiB gp3, **encrypted** (Advanced) |

Then allocate an **Elastic IP** and associate it with the instance, so the address does not change after a restart.

Set a **Budget alert** (Billing, Budgets) before the first launch.

## 2. Install Docker

Connect: `ssh -i key.pem ec2-user@<elastic-ip>`.

```bash
sudo dnf install -y docker git cronie
sudo systemctl enable --now docker crond
sudo usermod -aG docker ec2-user

sudo mkdir -p /usr/local/lib/docker/cli-plugins
sudo curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-aarch64 \
  -o /usr/local/lib/docker/cli-plugins/docker-compose
BUILDX_VERSION=$(curl -s https://api.github.com/repos/docker/buildx/releases/latest | grep -oP '"tag_name": "\K[^"]+')
sudo curl -SL "https://github.com/docker/buildx/releases/download/${BUILDX_VERSION}/buildx-${BUILDX_VERSION}.linux-arm64" \
  -o /usr/local/lib/docker/cli-plugins/docker-buildx
sudo chmod +x /usr/local/lib/docker/cli-plugins/*
```

Log out and log in again (the `docker` group), then check `docker compose version` and `docker buildx version`.

The Dockerfile needs Buildx (BuildKit), so do not skip it.

## 3. Start the application

```bash
git clone <repository-url> university-cms
cd university-cms
cp .env.example .env
nano .env
docker compose -f docker-compose.prod.yml up -d --build
```

In `.env` set `POSTGRES_PASSWORD`, `OWNER_EMAIL` and `OWNER_PASSWORD`. **Choose the final values before the first
start**: the OWNER account is created once by a Flyway migration, so changing `OWNER_EMAIL` or `OWNER_PASSWORD`
later does not change the existing account. To start again from zero, run
`docker compose -f docker-compose.prod.yml down -v` (this deletes the database).

Open `http://<elastic-ip>` and log in as the OWNER.

Useful commands (run in the project folder):

```bash
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f app
docker stats
```

## Sample data (optional, for a demo)

An empty database has only the OWNER. To add sample faculties, groups, teachers, students and lessons:

1. In `.env` set `SPRING_PROFILES_ACTIVE=create-sample-data`.
2. `docker compose -f docker-compose.prod.yml up -d`
3. Set the value back to empty in `.env`, so the next restart does not use the profile.

The data is added only to a database without faculties, so a restart never duplicates it. All sample users have the
password `Password1` (it is in the public README), including ADMIN and STAFF. On a server open to the internet reset
their passwords in the admin panel, or keep SSH/HTTP closed to other people, before you show the link to anybody.
The lessons cover the weeks around the day of the first start: from two weeks before to four weeks after it.

## 4. HTTPS and a domain

1. In the DNS of the domain, add an **A record** (for example `uni.example.org`) with the Elastic IP.
2. In `.env` set `SITE_ADDRESS=uni.example.org`.
3. `docker compose -f docker-compose.prod.yml up -d`

Caddy gets and renews the certificate itself. Ports 80 and 443 must be open.

## 5. Update

```bash
cd university-cms
git pull
docker compose -f docker-compose.prod.yml up -d --build
```

Flyway applies new migrations on start.

## 6. Backup

A daily dump at 03:00, kept for 14 days. Run `crontab -e` and add:

```cron
0 3 * * * cd /home/ec2-user/university-cms && mkdir -p /home/ec2-user/backups && docker compose -f docker-compose.prod.yml exec -T postgres pg_dump -U university university | gzip > /home/ec2-user/backups/university-$(date +\%F).sql.gz && find /home/ec2-user/backups -name '*.sql.gz' -mtime +14 -delete
```

Restore:

```bash
gunzip -c /home/ec2-user/backups/university-2026-01-01.sql.gz | docker compose -f docker-compose.prod.yml exec -T postgres psql -U university university
```

The dumps lie on the same disk as the database. For a real protection also create EBS snapshots of the volume, or copy
the dumps to another place.

## Costs

While the instance is running, you pay for it, for the disk and for the public IPv4 address. **Stop** the instance when
you do not need it: the disk and the Elastic IP stay (a small cost), and the compute stops. An Elastic IP that is not
associated with a running instance is charged too.
