# Little Threads — Local mTLS Certificates

All private keys, `.p12`/`.jks` keystores, and generated `.crt` files in this directory are ignored by Git (see `.gitignore`). Only this guide and `generate-certs.ps1` are tracked.

## Generate Local Dev Certificates

```powershell
.\certs\generate-certs.ps1
```

This creates:
- `ca.key`, `ca.crt` — Local CA (`LittleThreads-Dev-CA`)
- `billing-service.key`, `billing-service.crt`, `billing-service.p12`, `billing-service.pk8` — Server/client cert (SANs: `localhost`, `billing-service`, `127.0.0.1`)
- `postgres.key`, `postgres.crt` — PostgreSQL 16 server cert (SANs: `localhost`, `postgres`, `127.0.0.1`)
- `redis.key`, `redis.crt` — Redis 7 TLS server cert (SANs: `localhost`, `redis`, `127.0.0.1`)
- `order-service.*`, `api-gateway.*`, `smoke-client.*` — Peer/client certs and PKCS12 keystores
- `truststore.p12`, `truststore.jks` — CA truststores (default password: `changeit`)

## Check Expiration & SANs

```powershell
& "C:\Program Files\Git\usr\bin\openssl.exe" x509 -in certs\billing-service.crt -noout -subject -dates -ext subjectAltName
```

## Rotate Certificates

Re-run `.\certs\generate-certs.ps1` and restart the TLS Compose stack:

```powershell
.\certs\generate-certs.ps1
docker compose -f docker-compose.yml -f docker-compose.tls.yml up -d --force-recreate
```
