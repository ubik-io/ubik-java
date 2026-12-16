# ubik-java

Java library for the UBIK API: CDRs, call recordings and webhooks.

Its API can still change until version 1.0.

This page describes the next version. For 0.2.0, the latest released, see [its own page](https://github.com/ubik-io/ubik-java/tree/v0.2.0).

## Install

```xml
<dependency>
  <groupId>io.ubik</groupId>
  <artifactId>ubik-java</artifactId>
  <version>0.2.0</version>
</dependency>
```

The latest version is on [Maven Central](https://central.sonatype.com/artifact/io.ubik/ubik-java).

## Requirements

- Java 11 or later.
- One runtime dependency: [Gson](https://github.com/google/gson) 2.10.1 or later, which itself depends on nothing.

## Usage

Create an API key for your organization in UBIK, and download its key file. Then create one client and share it:

```java
import io.ubik.ApiKeyCredentials;
import io.ubik.UBIK;
import io.ubik.UBIKOptions;
import java.nio.file.Paths;

ApiKeyCredentials credentials = ApiKeyCredentials.fromFile(Paths.get("/path/to/key-file.json"));

UBIK client = UBIKOptions.newBuilder()
    .setOrgId("7d1f3a5c-2b4e-4f6a-8c9d-0e1f2a3b4c5d")
    .setCredentials(credentials)
    .build()
    .getService();
```

The client gets its access tokens itself, and gets a new one before each expires. It is safe to use from several threads.

Keep the key file secret: anyone who has it can call the API with the key's rights.

Without `setCredentials`, the client reads the key file named by the `UBIK_API_KEY_FILE` environment variable.

`setTimeout` sets how long each API call may take, 60 seconds by default. A file download gets 10 minutes.

### Errors

Every failed call throws a `UBIKException`, which has the HTTP status (`getStatusCode()`) and the id of the request (`getRequestId()`): give it to UBIK support to find the call.

| Exception | When |
|---|---|
| `PermissionDeniedException` | HTTP 403 |
| `NotFoundException` | HTTP 404 |
| `ConnectionException` | No answer: the network failed, or the timeout passed. The status is 0 |
| `UBIKException` | Any other status; or 0 when the thread was interrupted, or the file you download couldn't be written |

An id that is empty, `.` or `..` is an `IllegalArgumentException`, before anything is sent.

When the API key lacks a right, the client gets no access token: it is a `UBIKException` with the status 400 and `invalid_scope` in its message.

### Get a CDR and its recording

A cdr-add webhook gives you a CDR's id. Get the CDR, then save each recording's mixdown (every party in one MP3 file):

```java
CdrDetail cdr = client.cdrs().get(cdrId);
for (RecordingItem recording : cdr.getRecordingSessionList()) {
  if (recording.getState() != RecordingState.PROCESSED) {
    continue; // no file: for IN_PROGRESS and RECORDING_COMPLETE, get the CDR again later
  }
  try {
    client.recordings().downloadMixdownFile(
        cdr.getId(), recording.getMixdownFileId(), Paths.get(recording.getRecordingSessionId() + ".mp3"));
  } catch (RecordingUnavailableException e) {
    // This file will never exist: don't retry.
  }
}
```

### List CDRs

Find the calls that ended while your webhook was inactive:

```java
ListCdrsRequest request = ListCdrsRequest.newBuilder()
    .setStartTimestampMilli(Operator.GREATER_OR_EQUAL, from)
    .setStartTimestampMilli(Operator.LESS, to)
    .build();
for (CdrItem cdr : client.cdrs().list(request).iterateAll()) {
  // every CDR of every page, newest first
}
```

### Receive webhooks

Check each request with your webhook's signing secret, then read its event. Pass the body exactly as received:

```java
WebhookVerifier verifier = WebhookVerifier.fromSecret(System.getenv("UBIK_WEBHOOK_SECRET"));

WebhookEvent event;
try {
  event = verifier.verify(
      request.getHeader("webhook-id"),
      request.getHeader("webhook-timestamp"),
      request.getHeader("webhook-signature"),
      body);
} catch (WebhookVerificationException e) {
  // Not from UBIK, or too old: answer 400 and stop.
}
if (event.getType() == WebhookEventType.CDR_ADD) {
  CdrDetail cdr = client.cdrs().get(event.getCdrAddEvent().getCdrId());
}
// Answer 2xx within 10 seconds, also for event types you don't handle.
```

A value the API adds later, for example a new disposition or event type, reads as `UNRECOGNIZED`; `getDispositionValue()` gives the value as sent. An empty `""` in answered_by, hangup_by or a recording channel's side reads as `UNSPECIFIED`.

## Build

```bash
./mvnw verify
```

## Releases

See [RELEASING.md](RELEASING.md).

## Documentation

The UBIK API is documented at <https://ubik.io/en/developers/>.

## License

Apache License 2.0. See [LICENSE](LICENSE).
