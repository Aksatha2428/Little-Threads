FROM postgres:16

ENV POSTGRES_DB=billing_db \
    POSTGRES_USER=billing \
    POSTGRES_PASSWORD=billing

EXPOSE 5432

HEALTHCHECK --interval=5s --timeout=3s --retries=10 \
  CMD pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB" || exit 1
