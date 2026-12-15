#!/bin/bash

set -a
source .env
set +a

export GRPC_PORT="${1:-$GRPC_PORT}"
export SERVER_ROLE="${2:-$SERVER_ROLE}"
export BRANCH_ID="${3-${BRANCH_ID:-}}"

./mvnw spring-boot:run