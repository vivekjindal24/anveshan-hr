#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
. ./.env
set +a

if ! command -v jq >/dev/null 2>&1; then
  echo "jq is required to configure privileged-user MFA." >&2
  exit 1
fi

keycloak_ready=false
for _ in $(seq 1 60); do
  keycloak_container_id=$(docker compose ps -q keycloak)
  if [ -n "$keycloak_container_id" ] &&
    keycloak_health=$(docker inspect --format '{{.State.Health.Status}}' "$keycloak_container_id") &&
    [ "$keycloak_health" = "healthy" ]; then
    keycloak_ready=true
    break
  fi
  sleep 2
done

if [ "$keycloak_ready" != true ]; then
  echo "Keycloak service did not become healthy before MFA bootstrap." >&2
  exit 1
fi

docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh config credentials \
  --server http://localhost:8080 --realm master \
  --user "$KEYCLOAK_ADMIN" --password "$KEYCLOAK_ADMIN_PASSWORD" >/dev/null

client_id=$(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh get clients \
  -r "$KEYCLOAK_REALM" -q clientId="$KEYCLOAK_CLIENT_ID" --fields id --format csv --noquotes \
  | tr -d '\r' | tail -n 1)

if [ -z "$client_id" ]; then
  echo "Keycloak client ${KEYCLOAK_CLIENT_ID} was not found in realm ${KEYCLOAK_REALM}." >&2
  exit 1
fi

docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh update "clients/${client_id}" \
  -r "$KEYCLOAK_REALM" \
  -s secret="$KEYCLOAK_CLIENT_SECRET" \
  -s directAccessGrantsEnabled=false \
  -s 'redirectUris=["http://localhost/login/oauth2/code/keycloak","http://localhost:5173/login/oauth2/code/keycloak","http://localhost:8080/login/oauth2/code/keycloak","https://localhost/login/oauth2/code/keycloak"]' \
  -s 'webOrigins=["http://localhost","http://localhost:5173","http://localhost:8080","https://localhost"]' \
  -s 'attributes={"pkce.code.challenge.method":"","post.logout.redirect.uris":"http://localhost/*##http://localhost:5173/*##http://localhost:8080/*##https://localhost/*"}'

mapper_id=$(docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh get "clients/${client_id}/protocol-mappers/models" \
  -r "$KEYCLOAK_REALM" --fields id,name --format csv --noquotes \
  | tr -d '\r' | awk -F, '$2 == "realm_roles" {print $1}' | tail -n 1)

if [ -z "$mapper_id" ]; then
  docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh create "clients/${client_id}/protocol-mappers/models" \
    -r "$KEYCLOAK_REALM" \
    -s name=realm_roles -s protocol=openid-connect \
    -s protocolMapper=oidc-usermodel-realm-role-mapper \
    -s 'config={"multivalued":"true","userinfo.token.claim":"true","id.token.claim":"true","access.token.claim":"true","claim.name":"realm_access.roles","jsonType.label":"String"}'
else
  docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh update "clients/${client_id}/protocol-mappers/models/${mapper_id}" \
    -r "$KEYCLOAK_REALM" \
    -s name=realm_roles -s protocol=openid-connect \
    -s protocolMapper=oidc-usermodel-realm-role-mapper \
    -s 'config={"multivalued":"true","userinfo.token.claim":"true","id.token.claim":"true","access.token.claim":"true","claim.name":"realm_access.roles","jsonType.label":"String"}'
fi

kc() {
  docker compose exec -T keycloak /opt/keycloak/bin/kcadm.sh "$@"
}

encode_flow_alias() {
  printf '%s' "$1" | jq -sRr @uri
}

flow_exists() {
  kc get authentication/flows -r "$KEYCLOAK_REALM" \
    | jq -e --arg alias "$1" 'any(.[]; .alias == $alias)' >/dev/null
}

find_flow_with_authenticator() {
  local flow_alias="$1" provider="$2"
  local encoded_alias executions child_alias child_executions
  encoded_alias=$(encode_flow_alias "$flow_alias")
  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  if printf '%s' "$executions" | jq -e --arg provider "$provider" \
      'any(.[]; .level == 0 and .providerId == $provider)' >/dev/null; then
    printf '%s\n' "$flow_alias"
    return 0
  fi

  while IFS= read -r child_alias <&3; do
    encoded_alias=$(encode_flow_alias "$child_alias")
    child_executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
    if printf '%s' "$child_executions" | jq -e --arg provider "$provider" \
        'any(.[]; .level == 0 and .providerId == $provider)' >/dev/null; then
      printf '%s\n' "$child_alias"
      return 0
    fi
  done 3< <(printf '%s' "$executions" | jq -r \
    '.[] | select(.level == 0 and .authenticationFlow == true) | .displayName')
  return 1
}

find_subflow_alias() {
  local parent_alias="$1" display_name="$2"
  local encoded_parent executions
  encoded_parent=$(encode_flow_alias "$parent_alias")
  executions=$(kc get "authentication/flows/${encoded_parent}/executions" -r "$KEYCLOAK_REALM")
  printf '%s' "$executions" | jq -r --arg name "$display_name" \
    '[.[] | select(.level == 0 and .authenticationFlow == true and
      (.displayName == $name or ((.displayName // "") | endswith($name)))
    ) | .displayName] | first // empty'
}

find_conditional_otp_subflow() {
  local parent_alias="$1" encoded_parent parent_executions child_alias
  local encoded_child child_executions
  encoded_parent=$(encode_flow_alias "$parent_alias")
  parent_executions=$(kc get "authentication/flows/${encoded_parent}/executions" -r "$KEYCLOAK_REALM")
  while IFS= read -r child_alias <&3; do
    encoded_child=$(encode_flow_alias "$child_alias")
    child_executions=$(kc get "authentication/flows/${encoded_child}/executions" -r "$KEYCLOAK_REALM")
    if printf '%s' "$child_executions" | jq -e '
        any(.[]; .level == 0 and .providerId == "conditional-user-configured")
        and any(.[]; .level == 0 and
          (.providerId == "auth-otp-form" or .providerId == "auth-conditional-otp-form"))
      ' >/dev/null; then
      printf '%s\n' "$child_alias"
      return 0
    fi
  done 3< <(printf '%s' "$parent_executions" | jq -r \
    '.[] | select(.level == 0 and .authenticationFlow == true) | .displayName')
  return 1
}

set_execution_requirement() {
  local flow_alias="$1" execution_name="$2" requirement="$3"
  local encoded_alias executions execution
  encoded_alias=$(encode_flow_alias "$flow_alias")
  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  execution=$(printf '%s' "$executions" | jq -c --arg name "$execution_name" \
    '[.[] | select(.level == 0 and
      (.displayName == $name or ((.displayName // "") | endswith($name)))
    )] | first // empty')
  if [ -z "$execution" ] || [ "$execution" = "null" ]; then
    echo "Keycloak execution ${execution_name} was not found in flow ${flow_alias}." >&2
    return 1
  fi
  execution=$(printf '%s' "$execution" | jq --arg requirement "$requirement" \
    '.requirement = $requirement')
  kc update "authentication/flows/${encoded_alias}/executions" \
    -r "$KEYCLOAK_REALM" -b "$execution" >/dev/null
}

move_role_condition_before_otp() {
  local flow_alias="$1" encoded_alias executions condition otp
  local condition_priority otp_priority execution updated executions_to_update
  encoded_alias=$(encode_flow_alias "$flow_alias")
  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  condition=$(printf '%s' "$executions" | jq -c \
    '[.[] | select(.level == 0 and .providerId == "conditional-user-role")] | first // empty')
  otp=$(printf '%s' "$executions" | jq -c \
    '[.[] | select(.level == 0 and
      (.providerId == "auth-otp-form" or .providerId == "auth-conditional-otp-form"))
    ] | first // empty')
  condition_priority=$(printf '%s' "$condition" | jq -r '.priority // empty')
  otp_priority=$(printf '%s' "$otp" | jq -r '.priority // empty')
  if [ -z "$condition_priority" ] || [ -z "$otp_priority" ] || [ "$condition_priority" -lt "$otp_priority" ]; then
    return 0
  fi

  executions_to_update=$(printf '%s' "$executions" | jq -c --argjson priority "$otp_priority" \
    --arg condition_id "$(printf '%s' "$condition" | jq -r '.id')" \
    '[.[] | select(.level == 0 and .priority >= $priority and .id != $condition_id)] | sort_by(-.priority)[]')
  while IFS= read -r execution <&3; do
    updated=$(printf '%s' "$execution" | jq '.priority += 1')
    kc update "authentication/flows/${encoded_alias}/executions" \
      -r "$KEYCLOAK_REALM" -b "$updated" >/dev/null
  done 3<<< "$executions_to_update"

  condition=$(printf '%s' "$condition" | jq --argjson priority "$otp_priority" \
    '.priority = $priority')
  kc update "authentication/flows/${encoded_alias}/executions" \
    -r "$KEYCLOAK_REALM" -b "$condition" >/dev/null
}

ensure_role_condition() {
  local flow_alias="$1" negate="$2" condition execution_id config_id
  local encoded_alias executions config_payload config
  encoded_alias=$(encode_flow_alias "$flow_alias")
  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  condition=$(printf '%s' "$executions" | jq -c \
    '[.[] | select(.level == 0 and .providerId == "conditional-user-role")] | first // empty')
  if [ -z "$condition" ] || [ "$condition" = "null" ]; then
    kc create "authentication/flows/${encoded_alias}/executions/execution" \
      -r "$KEYCLOAK_REALM" -s provider=conditional-user-role >/dev/null
    executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
    condition=$(printf '%s' "$executions" | jq -c \
      '[.[] | select(.level == 0 and .providerId == "conditional-user-role")] | first // empty')
  fi
  execution_id=$(printf '%s' "$condition" | jq -r '.id // empty')
  config_id=$(printf '%s' "$condition" | jq -r '.authenticationConfig // empty')
  if [ -z "$execution_id" ]; then
    echo "Keycloak role condition in flow ${flow_alias} has no identifier." >&2
    return 1
  fi

  set_execution_requirement "$flow_alias" "Condition - user role" REQUIRED
  if [ -n "$config_id" ]; then
    config=$(kc get "authentication/config/${config_id}" -r "$KEYCLOAK_REALM" \
      | jq --arg role "$mfa_role" --arg negate "$negate" \
        '.config.condUserRole = $role | .config.negate = $negate')
    kc update "authentication/config/${config_id}" -r "$KEYCLOAK_REALM" -b "$config" >/dev/null
  else
    config_payload=$(jq -n --arg alias "${flow_alias}-role-condition" \
      --arg role "$mfa_role" --arg negate "$negate" \
      '{alias: $alias, config: {condUserRole: $role, negate: $negate}}')
    kc create "authentication/executions/${execution_id}/config" \
      -r "$KEYCLOAK_REALM" -b "$config_payload" >/dev/null
  fi

  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  condition=$(printf '%s' "$executions" | jq -c \
    '[.[] | select(.level == 0 and .providerId == "conditional-user-role")] | first // empty')
  config_id=$(printf '%s' "$condition" | jq -r '.authenticationConfig // empty')
  if [ -z "$config_id" ] || ! kc get "authentication/config/${config_id}" -r "$KEYCLOAK_REALM" \
      | jq -e --arg role "$mfa_role" --arg negate "$negate" \
        '.config.condUserRole == $role and .config.negate == $negate' >/dev/null; then
    echo "Role condition in flow ${flow_alias} could not be verified." >&2
    return 1
  fi
}

ensure_otp_execution() {
  local flow_alias="$1" encoded_alias executions otp
  encoded_alias=$(encode_flow_alias "$flow_alias")
  executions=$(kc get "authentication/flows/${encoded_alias}/executions" -r "$KEYCLOAK_REALM")
  otp=$(printf '%s' "$executions" | jq -c \
    '[.[] | select(.level == 0 and .providerId == "auth-otp-form")] | first // empty')
  if [ -z "$otp" ] || [ "$otp" = "null" ]; then
    kc create "authentication/flows/${encoded_alias}/executions/execution" \
      -r "$KEYCLOAK_REALM" -s provider=auth-otp-form >/dev/null
  fi
  set_execution_requirement "$flow_alias" "OTP Form" REQUIRED
}

mfa_role="hrms-privileged-mfa"
if ! kc get "roles/${mfa_role}" -r "$KEYCLOAK_REALM" >/dev/null 2>&1; then
  kc create roles -r "$KEYCLOAK_REALM" \
    -s "name=${mfa_role}" \
    -s "description=Requires TOTP for privileged HRMS access" >/dev/null
fi

mfa_role_id=$(kc get "roles/${mfa_role}" -r "$KEYCLOAK_REALM" \
  --fields id --format csv --noquotes | tr -d '\r' | tail -n 1)
if [ -z "$mfa_role_id" ]; then
  echo "Keycloak role ${mfa_role} could not be resolved." >&2
  exit 1
fi

for role in platform-admin hr-admin payroll-admin payroll-approver; do
  if ! kc get "roles/${role}" -r "$KEYCLOAK_REALM" >/dev/null 2>&1; then
    echo "Keycloak privileged role ${role} was not found in realm ${KEYCLOAK_REALM}." >&2
    exit 1
  fi

  composites=$(kc get "roles/${role}/composites" -r "$KEYCLOAK_REALM")
  if ! printf '%s' "$composites" | jq -e --arg role "$mfa_role" \
      'any(.[]; .name == $role)' >/dev/null; then
    composite_payload=$(jq -n --arg id "$mfa_role_id" --arg name "$mfa_role" \
      '[{id: $id, name: $name}]')
    kc create "roles/${role}/composites" -r "$KEYCLOAK_REALM" -b "$composite_payload" >/dev/null
  fi
done

realm=$(kc get "realms/${KEYCLOAK_REALM}" -r master)
browser_flow=$(printf '%s' "$realm" | jq -r '.browserFlow // "browser"')
hrms_browser_flow="hrms browser"
if ! flow_exists "$hrms_browser_flow"; then
  encoded_browser_flow=$(encode_flow_alias "$browser_flow")
  kc create "authentication/flows/${encoded_browser_flow}/copy" -r "$KEYCLOAK_REALM" \
    -s "newName=${hrms_browser_flow}" >/dev/null
fi

if ! forms_flow=$(find_flow_with_authenticator "$hrms_browser_flow" auth-username-password-form); then
  echo "Copied Keycloak browser flow has no username/password forms subflow." >&2
  exit 1
fi

privileged_flow="hrms privileged MFA"
forms_flow_encoded=$(encode_flow_alias "$forms_flow")
if [ -z "$(find_subflow_alias "$forms_flow" "$privileged_flow")" ]; then
  kc create "authentication/flows/${forms_flow_encoded}/executions/flow" \
    -r "$KEYCLOAK_REALM" -s "alias=${privileged_flow}" \
    -s type=basic-flow \
    -s "description=Require TOTP for privileged HRMS roles" >/dev/null
fi
set_execution_requirement "$forms_flow" "$privileged_flow" CONDITIONAL
ensure_role_condition "$privileged_flow" false
ensure_otp_execution "$privileged_flow"

if ! default_2fa_flow=$(find_conditional_otp_subflow "$forms_flow"); then
  echo "The copied browser flow has no conditional OTP subflow to exclude privileged users from." >&2
  exit 1
fi
ensure_role_condition "$default_2fa_flow" true
move_role_condition_before_otp "$default_2fa_flow"

if [ "$browser_flow" != "$hrms_browser_flow" ]; then
  kc update "realms/${KEYCLOAK_REALM}" -r master -s "browserFlow=${hrms_browser_flow}" >/dev/null
fi

realm=$(kc get "realms/${KEYCLOAK_REALM}" -r master)
if [ "$(printf '%s' "$realm" | jq -r '.browserFlow')" != "$hrms_browser_flow" ]; then
  echo "The HRMS privileged MFA browser flow was not bound to realm ${KEYCLOAK_REALM}." >&2
  exit 1
fi

echo "Keycloak client ${KEYCLOAK_CLIENT_ID} and privileged-user MFA are configured."
