ARG BASE_IMAGE=postgres:17.12-alpine3.24
ARG BUILDER_IMAGE=golang:1.27.3-alpine

FROM ${BUILDER_IMAGE} AS gosu-builder
ARG GOSU_COMMIT=29b939aa5bd4dc588af765b8248f6e39150d2565
RUN apk add --no-cache git \
    && git init /src/gosu \
    && cd /src/gosu \
    && git remote add origin https://github.com/tianon/gosu.git \
    && git fetch --depth 1 origin "${GOSU_COMMIT}" \
    && git checkout --detach FETCH_HEAD

WORKDIR /src/gosu
RUN go get golang.org/x/sys@v0.48.0 \
    && CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /gosu .

FROM ${BASE_IMAGE}
USER root
RUN apk upgrade --no-cache
COPY --from=gosu-builder /gosu /usr/local/bin/gosu
