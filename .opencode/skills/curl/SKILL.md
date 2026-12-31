---
name: curl
description: Fetch HTTP APIs quickly with curl for debugging and validation.
---

## What I do
- Build and run `curl` requests for REST endpoints.
- Capture status, headers, and response payloads for diagnostics.

## Typical usage
- `curl -sS <url>`
- `curl -i <url>`
- `curl -X POST <url> -H "Content-Type: application/json" -d '{"key":"value"}'`

## Guardrails
- Avoid printing secrets or tokens in shared logs.
- Prefer explicit timeouts for unstable endpoints.
