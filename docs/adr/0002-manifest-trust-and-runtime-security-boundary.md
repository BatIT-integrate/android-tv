# ADR 0002: Manifest trust and runtime security boundary

Дата: 2026-08-16

## Status

Accepted

## Context

Android TV applet для `Universal Media Portal` є manifest-driven runtime. Він не читає CMS напряму, а отримує `Universal App Manifest` через `MANIFEST_URL`, bundled asset або локальний fallback. Manifest може визначати navigation, playback, telemetry endpoint, DRM configuration, external intents, app shortcuts, entitlement requirements та інші runtime behaviors.

Це означає, що manifest є зовнішнім input для клієнта і не повинен автоматично вважатися trusted state лише через те, що його вдалося завантажити.

Потрібно чітко відділити:

```text
Portal/CMS authoritative state
        ↓
Manifest builder/publisher
        ↓
Published Universal App Manifest
        ↓
Android validation + policy boundary
        ↓
Runtime adapters
```

## Decision

### 1. Manifest is data, not authority

Android runtime MUST treat every downloaded manifest as untrusted configuration until it passes local validation.

Validation має включати щонайменше:

- supported `schemaVersion`;
- required structural fields;
- unique/valid content identifiers;
- valid playback declarations;
- supported URI schemes;
- valid endpoint syntax;
- rejection of malformed or contradictory security-sensitive fields.

Unknown optional fields may be ignored for forward compatibility, але невідомі або некоректні security-sensitive значення не повинні silently widen runtime capabilities.

### 2. Published manifest provenance

Production publication SHOULD provide traceable metadata for each published manifest version:

```text
manifestId
projectId
version
schemaVersion
generatedAt
generatedBy
sourceRevision
environment
publisher
contentHash
status
```

Where practical, the distribution layer SHOULD support integrity verification through checksum/hash and MAY add a signed-manifest mechanism in a future ADR.

The runtime SHOULD expose the accepted manifest version/hash in diagnostics and telemetry without exposing secrets.

### 3. Freshness and rollback safety

Production manifest delivery SHOULD support:

- explicit versioning;
- `issuedAt` and/or `expiresAt` when server policy requires freshness;
- last-known-good fallback;
- rejection/quarantine of malformed new manifests;
- protection against accidental downgrade to a known older manifest when rollback is not explicitly authorized.

Bundled development fixtures remain valid local fallbacks and are not equivalent to production publication trust.

### 4. Capability-based adapter execution

Manifest fields express requested behavior. They do not grant unlimited Android capabilities.

Before an external or privileged adapter executes, runtime policy MUST validate the requested capability.

Examples:

- external URL/deep-link schemes must be allowlisted;
- web URLs must use allowed schemes and production host policy;
- `appShortcut` package names/deep links must pass platform policy;
- telemetry destinations must pass endpoint policy;
- DRM license URLs must pass DRM host policy;
- manifest content must not provide arbitrary auth headers, API secrets or privileged credentials.

Conceptually:

```text
manifest request
      ↓
capability resolver
      ↓
policy check
      ↓
platform adapter
      ↓
execution
```

### 5. State boundaries

The runtime recognizes three distinct classes of state:

```text
Published manifest = published configuration
Local app state     = device/runtime state
Backend/CMS state   = authoritative business/user state
```

Local app state may include resume position, local cache metadata, development unlock state and UI/search state.

The Android applet MUST NOT write locally inferred state directly into CMS/admin APIs. Any future server state mutation must use an explicit backend API with validation, authorization and transactional semantics.

AI-generated or inferred state, if introduced later, is advisory input only and MUST NOT become authoritative backend state without the same validation/authorization boundary.

### 6. Telemetry and observability

Security and runtime decisions should be observable through a stable event envelope such as:

```text
eventId
sessionId
deviceIdHash
appId
manifestId
manifestVersion
contentId
eventType
adapter
result
errorCode
timestamp
appVersion
```

Useful event categories include:

```text
manifest_fetch_failed
manifest_validation_failed
manifest_fallback_used
playback_started
playback_failed
entitlement_denied
external_intent_blocked
drm_failed
deep_link_rejected
adapter_not_supported
```

Telemetry MUST remain non-blocking for playback and MUST NOT contain secrets, raw auth credentials, payment data or unnecessary raw user PII.

## Consequences

- Android TV remains a thin runtime client for `Universal Media Portal` rather than becoming an independent business-logic authority.
- Manifest publication and runtime execution gain an explicit trust boundary.
- New adapters must be capability-scoped instead of accepting arbitrary manifest-directed execution.
- Last-known-good and validation behavior can be hardened independently from CMS implementation details.
- Future AI/recommendation features inherit the same rule: model output is not authoritative state and is not a security boundary.
- Some controls (signed manifests, production allowlists, rollback policy, provenance storage) require corresponding portal/publisher support and are documented here before full backend implementation.
