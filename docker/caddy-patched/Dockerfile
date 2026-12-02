ARG BUILDER_IMAGE=caddy:2.11.9-builder
ARG BASE_IMAGE=caddy:2.11.9-alpine

FROM ${BUILDER_IMAGE} AS caddy-builder
ARG CADDY_VERSION=v2.11.9
RUN xcaddy build "${CADDY_VERSION}" \
    --replace golang.org/x/net@v0.60.0=golang.org/x/net@v0.62.0 \
    --output /usr/bin/caddy

FROM ${BASE_IMAGE}
USER root
RUN apk upgrade --no-cache
COPY --from=caddy-builder /usr/bin/caddy /usr/bin/caddy
RUN setcap cap_net_bind_service=+ep /usr/bin/caddy
