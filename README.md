# ubik-java

Java library for the UBIK API: call history and recordings, your organization and its login accounts, phone numbers, phones, users, extensions, files and audio, virtual receptionists, music on hold, contacts, call conversations, fax, billing, and webhooks.

Its API can still change until version 1.0.

## Install

```xml
<dependency>
  <groupId>io.ubik</groupId>
  <artifactId>ubik-java</artifactId>
  <version>0.3.1</version>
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

Find the calls of a conversation: with a call conversation id, the period has no default and no limit, but a period, resource or direction you set still applies.

```java
ListCdrsRequest request = ListCdrsRequest.newBuilder()
    .addCallConversationId(callConversationId)
    .build();
```

### One recording

A recording's state and file ids, without the whole CDR. When it is `PROCESSED`, `getDownloadUrl()` is a link to its mixdown, valid 5 minutes; it is `""` in every other state:

```java
Recording recording = client.recordings().get(cdrId, recordingSessionId);
```

### Call quality

The audio quality of a call, for each leg of the organization's phones, is kept 15 days:

```java
Quality quality = client.cdrs().getQuality(cdrId);
if (quality.getState() == QualityState.AVAILABLE) {
  for (QualityLeg leg : quality.getLegs()) {
    Double lossPercent = leg.getLossPercent(); // null when it wasn't measured; 0 is a measurement
    // Its graph, page by page (from 0 to leg.getPageCount() - 1), in slices of 1000 ms:
    QualityPage page = client.cdrs().getQualityPage(cdrId, leg.getLegId(), 0, 1000);
    for (QualityBucket bucket : page.getBuckets()) {
      Double networkMilli = bucket.getNetworkMilli(); // null when the slice couldn't measure it
    }
  }
}
```

A call older than 15 days comes back with the state `EXPIRED`, and one without quality data with `NONE`: both are answers, not errors. `getQualityPage` on such a call is a `NotFoundException`. When the quality data can't be read, both throw a `UBIKException` with the status 502: try again later. Without a page the API gives page 0, and without a slice size (or with 0) slices of 250 ms; a size is from 100 to 60000.

### Call totals

The totals of the calls with outside numbers, per half-hour (UTC), over a period of at most 366 days. Add the half-hours up in your own time zone.

```java
// Incoming calls: how each one ended, the waits, the holds, the callbacks of missed calls.
TotalsResponse incoming = client.cdrs().getTotals(
    TotalsRequest.newBuilder(periodStartMilli, periodEndMilli).build());
for (TotalRow row : incoming.getTotalList()) {
  long halfHour = row.getStartTimestampMilli();
  int answered = row.getAnsweredCount();
  List<Integer> byWait = row.getWaitCountList(); // one count per band of incoming.getWaitBandListMilli()
}

// Outgoing calls, here those one user placed: also added up per user and per phone.
OutboundTotalsResponse outgoing = client.cdrs().getOutboundTotals(
    OutboundTotalsRequest.newBuilder(periodStartMilli, periodEndMilli)
        .setResourceType(OutboundTotalsResourceType.USER)
        .setResourceId(userId)
        .build());
```

The period's end is excluded. With a resource type (incoming: `PHONE_NUMBER`, `EXTENSION` or `USER`; outgoing: `USER` or `PHONE`), set its id too: `build()` refuses one without the other, as the API does. Internal calls are never counted, nor emergency calls in the outgoing totals.

### Organization

```java
GetOrgResponse org = client.org().get();
String name = org.getName();
boolean suspended = org.getSuspended();
Activation activation = org.getActivation(); // ONBOARDING ... ACTIVE, DELETED
```

An organization made of several businesses has one billing identity per business, and its invoice is split between them:

```java
import io.ubik.cdr.Operator;
import io.ubik.invoice.*;
import io.ubik.org.BillingIdentity;
import io.ubik.phonenumber.*;

for (BillingIdentity identity : client.billingIdentities().list().iterateAll()) {
  // The phone numbers whose costs go to it; an empty id finds those without one.
  Page<GetPhoneNumberResponse> numbers = client.phoneNumbers().list(ListPhoneNumberRequest.newBuilder()
      .setBillingIdentityId(Operator.EQUAL, identity.getId())
      .build());
}

// Each part of an invoice; empty when the invoice isn't split.
for (InvoiceBillingIdentityResponse part : client.invoices().get(invoiceId).getBillingIdentities()) {
  long totalCents = part.getTotalCents(); // its share, taxes included
  DocumentResponse page = client.invoices().getDocument(invoiceId, Language.EN, part.getId());
}
```

Every API key can read the billing identities; the invoices need the right "Billing: Read". Only an administrator adds, renames or removes a billing identity, or changes a phone number's, in UBIK.

### Login accounts

What people sign in to UBIK with. The people your phones belong to are the [users](#users).

```java
import io.ubik.cdr.Operator;
import io.ubik.loginaccount.*;

// Search, as typed in a search box: the first 100 matches, best first.
ListUserResponse found = client.loginAccounts().search("julie");

// Every login account, by email ascending, or filtered and sorted.
for (GetUserResponse account : client.loginAccounts().list().iterateAll()) {
  String email = account.getEmail();
}
ListUserRequest request = ListUserRequest.newBuilder()
    .setLastActivityTimestampMilli(Operator.GREATER, sinceMilli)
    .setSort(UserSortField.LAST_ACTIVITY_TIMESTAMP_MILLI, false)
    .build();
Page<GetUserResponse> active = client.loginAccounts().list(request);

// One login account, by email: its case doesn't matter.
GetUserResponse julie = client.loginAccounts().get("julie@example.com");
List<String> rights = julie.getScopeList();
List<UserGroup> groups = julie.getGroupList(); // the groups it is in
```

Every API key can read the organization and its login accounts: no right to give. In a list filter, give emails in lowercase: the API compares them exactly. Several values in one filter are alternatives, so `NOT_EQUAL` with several values matches every one.

### Groups

A group is a set of [login accounts](#login-accounts) that can own users, phones, extensions and so on: its members may change what it owns.

```java
import io.ubik.loginaccount.*;

for (GroupInList group : client.groups().list().iterateAll()) { // by name
  long members = group.getMemberCount();
}

GetGroupResponse group = client.groups().get(groupId);
List<GroupMember> members = group.getMemberList(); // email, name and picture

// Give a phone to a group when you add it, or later. The owners sent replace the ones it has.
client.phones().add(AddPhoneRequest.newBuilder("Front desk").setAuthGroupId(group.getId()).build());
client.phones().update(phoneId, UpdatePhoneRequest.newBuilder()
    .setOwnerEmails("julie@example.com")
    .setOwnerAuthGroupIds(group.getId())
    .build());
```

Extensions, virtual receptionists, music on hold and phone numbers have owners too, with the same setters (a phone number has no owner when added). Users have owners too, to read only. Every API key can read the groups. Only an administrator adds, changes or removes one, in UBIK.

### Phone numbers

```java
// Search by digits: the first 100 matches. Or every phone number, pending ones included.
PublicListPhoneNumberResponse found = client.phoneNumbers().search("514");
ListPhoneNumberRequest active = ListPhoneNumberRequest.newBuilder()
    .setStatus(Operator.EQUAL, PhoneNumberStatus.ACTIVE)
    .build();
for (GetPhoneNumberResponse number : client.phoneNumbers().list(active).iterateAll()) {
  String e164 = number.getPhoneNumberE164();
}

// Where calls go, business hours and holidays: only the parts set change.
GetPhoneNumberResponse updated = client.phoneNumbers().update(phoneNumberId,
    UpdatePhoneNumberRequest.newBuilder()
        .setIncomingCallsOpen(IncomingCallsUpdate.extension(extensionId))
        .setIncomingCallsClosed(IncomingCallsUpdate.ivr(ivrId))
        .setBusinessHours(ScheduleUpdate.newBuilder()
            .setMonday(TimeInterval.of(9, 0, 12, 0), TimeInterval.of(13, 0, 17, 0))
            .setSunday() // closed all day
            .build())
        .setHolidays(List.of(Holiday.fixed("Christmas", startMilli, endMilli,
            IncomingCalls.voicemail(extensionId))))
        .build());

// Check an emergency address before sending it.
Address address = Address.newBuilder()
    .setLine1("1 Example Street").setCity("Montreal").setZoneCode("QC")
    .setPostalCode("H2X 1Y4").setCountryCode("CA")
    .build();
ValidateEmergencyAddressResponse answer = client.phoneNumbers().checkEmergencyAddress(
    ValidateEmergencyAddressRequest.newBuilder(address).build());
if (answer.getValid()) {
  client.phoneNumbers().update(phoneNumberId,
      UpdatePhoneNumberRequest.newBuilder().setEmergencyAddress(address).build());
}

client.phoneNumbers().remove(phoneNumberId); // can't be undone
```

Every API key can read the phone numbers and check an address. Updating and removing need the right "Phone numbers: Read / Write". A refused address is an answer (`getValid()` false, with the provider's message and suggestion), not an error. Removing your organization's last active or pending phone number is refused with a 409.

### Phones

```java
// Search, or every phone by description; here the phones without a user.
PublicListPhoneResponse found = client.phones().search("front desk");
ListPhoneRequest withoutUser = ListPhoneRequest.newBuilder()
    .setUserId(Operator.EQUAL, "")
    .build();
for (PublicGetPhoneResponse phone : client.phones().list(withoutUser).iterateAll()) {
  String description = phone.getDescription();
}

// Add a SIP phone, then give it a user and caller IDs: only the settings set change.
String phoneId = client.phones().add(AddPhoneRequest.newBuilder("Front desk").build())
    .getPhone().getId();
PublicGetPhoneResponse updated = client.phones().update(phoneId,
    UpdatePhoneRequest.newBuilder()
        .setUserId(userId)
        .setInternalCallerId(ApiCallerId.of("Front desk", "201"))
        .setExternalCallerId(ApiCallerId.anonymous())
        .setCallRecordingSettings(CallRecordingSettings.of(true, true))
        .build());

client.phones().update(phoneId, UpdatePhoneRequest.newBuilder().removeUser().removeAddress().build());
client.phones().remove(phoneId); // with its SIP password; can't be undone
```

Every API key can read the phones. Adding, updating and removing need the right "Phones: Read / Write". Giving a phone another user, or removing its user, turns call recording off unless the same update sets it. Turning recording on for a phone without a user, or whose user lacks the call recording add-on, is refused with a 409.

### Users

The people of your organization, whose phones these are. They aren't the [login accounts](#login-accounts) people sign in to UBIK with: a user may be linked to one, or have none.

```java
import io.ubik.cdr.Operator;
import io.ubik.user.*;

// Search, as typed in a search box: the first 100 matches.
ListUserResponse found = client.users().search("Julie");

// Every user, by name, or filtered and sorted; here the users of one billing identity.
// An empty id finds the users without one.
ListUserRequest ofIdentity = ListUserRequest.newBuilder()
    .setBillingIdentityId(Operator.EQUAL, billingIdentityId)
    .build();
for (GetUserResponse user : client.users().list(ofIdentity).iterateAll()) {
  String name = user.getFullname();
}

GetUserResponse user = client.users().get(userId);
GetUserResponseAuthUser account = user.getAuthUser(); // its login account; null without one
GetUserResponseBillingIdentity identity = user.getBillingIdentity(); // null when its costs aren't categorized
List<OwnerAuthGroup> ownerGroups = user.getOwnerAuthGroupList(); // the groups that own it
```

Every API key can read the users. They are added, changed and removed in UBIK. In a search's answer, the language is always empty, the call recording add-on always false and its time always 0: read them with `get` or `list`.

### Extensions

```java
import io.ubik.extension.*;
import io.ubik.phonenumber.ScheduleUpdate;
import io.ubik.phonenumber.TimeInterval;

// Search, or every extension by number.
ListExtensionResponse found = client.extensions().search("sales");
for (GetExtensionResponse extension : client.extensions().list().iterateAll()) {
  long number = extension.getNumber();
}

// Add an extension (open all week, no phone, its own mailbox), then change only what is set.
String extensionId = client.extensions()
    .add(AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal").setNumber(200).build())
    .getId();
client.extensions().update(extensionId, UpdateExtensionRequest.newBuilder()
    .setIncomingCallsOpen(IncomingCallsUpdate.newBuilder()
        .setPhoneListConfig(ExtensionPhoneListConfig.of(25, phoneId))
        .setTransferConfig(ExtensionTransferConfig.cellphone("+15145550123", 30))
        .build())
    .setBusinessHours(ScheduleUpdate.newBuilder()
        .setMonday(TimeInterval.of(9, 0, 17, 0))
        .build())
    .setVoicemailNotification(ExtensionVoicemailNotification.newBuilder()
        .setEmails(VoicemailNotificationEmail.of("sales@example.com", "en", true, false))
        .build())
    .setOwnerEmails("julie@example.com")
    .build());

client.extensions().update(extensionId,
    UpdateExtensionRequest.newBuilder().removeHolidays().removeAnnouncement().build());
client.extensions().remove(extensionId); // with its audio files; can't be undone
```

Every API key can read the extensions. Adding, updating and removing need the right "Extensions: Read / Write". A part set replaces the stored one as a whole: a list is replaced, not merged. Business hours, time intervals and holiday periods are the same classes as for phone numbers.

### Audio files

```java
import io.ubik.storage.PublicGetFileResponse;

// Upload and convert in one call: added, uploaded, scanned, converted. Waits up to 1 hour by default.
byte[] content = Files.readAllBytes(Path.of("greeting.mp3"));
PublicGetFileResponse converted = client.audio().upload(content, "Main menu greeting.mp3");
String audioFileId = converted.getId(); // what extensions, phones, receptionists and music on hold take
```

A file or conversion that fails throws `FileStatusException`: `getStatus()` names the status (`FAILED_ANTIVIRUS`, `CONVERSION_ERROR`…). When the time runs out, `ConnectionException` names the step. To cancel, interrupt the thread.

### Files

```java
import io.ubik.Subscription;
import io.ubik.storage.*;

// Add a file, follow it, then send its content.
FileDescriptor file = client.storage().add(AddFileRequest.newBuilder("Price list.pdf", "DOCUMENT").build());
try (Subscription subscription = client.storage().subscribe(file.getId(), update -> {
  Status status = update.getFile().getStatus(); // UPLOADING, SCANNING, ... then DONE or a failure
})) {
  client.storage().upload(file.getId(), content);
  // ... wait for DONE
}

PublicGetFileResponse stored = client.storage().get(file.getId());
String link = stored.getDownloadUrl(); // valid 5 minutes
client.storage().remove(file.getId()); // a DONE file: its content is erased
```

Every API key can use files and audio files. Subscribe after `add()` and before `upload()`, so no status is missed. A subscription reconnects on its own, calling `onReconnect()` (updates sent while it was down are lost: read the file again), and stays open after a final status: close it. Its listener is called one at a time, on the subscription's own daemon thread. An upload is at most 100 MB and has 10 minutes. On Java 11, an interrupted upload keeps sending in the background.

### Virtual receptionists

```java
import io.ubik.ivr.*;

// Search, or every virtual receptionist by creation time.
ListIvrResponse found = client.ivr().search("main menu");
for (GetIvrResponse ivr : client.ivr().list().iterateAll()) {
  TransferType keyOne = ivr.getIncomingCalls().getOne().getType();
}

// Add one with a converted greeting (every key DISABLED, one play, 5 s wait, then HANGUP).
String greetingId = client.audio().upload(content, "Main menu greeting.mp3").getId();
String ivrId = client.ivr()
    .add(AddIvrRequest.newBuilder("Main menu", greetingId, Language.EN).build())
    .getId();

// Change only what is set: each key set is replaced, the others stay.
client.ivr().update(ivrId, UpdateIvrRequest.newBuilder()
    .setIncomingCalls(IncomingCallsUpdate.newBuilder()
        .setOne(IvrTransferConfig.extension(extensionId))
        .setNine(IvrTransferConfig.directory())
        .setZero(IvrTransferConfig.voicemail(extensionId))
        .build())
    .setPlayAudioNbTimes(2)
    .setOnAudioComplete(IvrTransferConfig.hangup())
    .build());

client.ivr().remove(ivrId); // with its greeting; can't be undone
```

Every API key can read the virtual receptionists. Adding, updating and removing need the right "Virtual receptionists: Read / Write". A replaced greeting is deleted. DISABLED is not routed: on a key, the caller hears that the option is invalid; at the end of the greeting, the greeting plays again. A key whose extension or receptionist no longer exists reads as DISABLED. A type or language this library doesn't know yet reads as `UNRECOGNIZED`, and `getTypeValue()` or `getLanguageValue()` gives it.

### Music on hold

```java
import io.ubik.moh.*;

// Search, or every music on hold by description; the default one is listed too.
ListMohResponse found = client.moh().search("hold");
for (GetMohResponse moh : client.moh().list().iterateAll()) {
  List<OrderedFile> files = moh.getAudioFileList(); // in the order they play
}

// Add one, then give it its audio files in the order they play: the library numbers them.
String greetingId = client.audio().upload(content, "Store greeting.mp3").getId();
String mohId = client.moh().add("Store").getId();
client.moh().update(mohId, UpdateMohRequest.newBuilder()
    .setAudioFiles(
        AudioFileUpdate.custom(greetingId),
        AudioFileUpdate.system(SystemAudioFileId.JAZZ))
    .build());

// The list replaces the whole list: rebuild it from what you read to add or take out a file.
List<AudioFileUpdate> keep = new ArrayList<>();
for (OrderedFile file : client.moh().get(Moh.DEFAULT_ID).getAudioFileList()) {
  keep.add(AudioFileUpdate.of(file.getAudioFile()));
}
keep.add(AudioFileUpdate.system(SystemAudioFileId.PIANO));
client.moh().update(Moh.DEFAULT_ID, UpdateMohRequest.newBuilder().setAudioFiles(keep).build());

// Listen to a system music file (a WAV).
client.moh().downloadSystemAudio(SystemAudioFileId.JAZZ, Paths.get("jazz.wav"));

client.moh().remove(mohId); // can't be undone; its audio files are kept
```

Every API key can read the music on hold and the system music. Adding, updating and removing need the right "Music on hold: Read / Write". At most 16 audio files, each once. The default music on hold (`Moh.DEFAULT_ID`) can't be renamed or removed; its audio files can change. The phones that used a removed music on hold switch to the default one shortly after. A system music file this library doesn't know yet reads as `UNRECOGNIZED`: `getIdValue()` gives its id, which `AudioFileUpdate.system(String)` and `downloadSystemAudio(String, …)` take.

### Organization contacts

```java
import io.ubik.contact.*;

// Search by name, company or number, or every contact, oldest first.
ListContactResponse found = client.contacts().search("Tremblay");
for (Contact contact : client.contacts().list().iterateAll()) {
  String firstNumber = contact.getPhoneNumberList().get(0).getPhoneNumberE164();
}

// Add one every member sees: 1 to 10 numbers in E.164 format.
String contactId = client.contacts()
    .add(AddContactRequest.newBuilder("Marie Tremblay", PhoneNumber.of("+15145550142", "Cell"))
        .setCompanyName("Tremblay inc.")
        .build())
    .getId();

// Change only what is set: a new number list replaces every number.
client.contacts().update(contactId, UpdateContactRequest.newBuilder()
    .setPhoneNumbers(PhoneNumber.of("+15145550142", "Cell"), PhoneNumber.of("+14505550187", "Office"))
    .build());

// Follow the changes: a notice holds the id; read the contact again.
Subscription subscription = client.contacts().subscribe(new SubscriptionListener<ChangeNotice>() {
  @Override public void onUpdate(ChangeNotice notice) {
    try {
      Contact changed = client.contacts().get(notice.getId());
    } catch (NotFoundException removed) {
      // It was removed.
    }
  }
  @Override public void onReconnect() { /* notices may have been lost: read the list again */ }
});

client.contacts().remove(contactId); // can't be undone
subscription.close();
```

Every API key can read and follow the organization's contacts. Adding, updating and removing need the right "Organization contacts: Read / Write". The server renews the websocket every 10 minutes: the next one opens before the old one closes, so the same notice can come twice; `onReconnect` is called only when notices may have been lost. A person's own contacts and contact views need a person signed in to a UBIK app, which this library can't do yet.

An app that keeps a copy of the contacts can read them only when they changed. The list has a change number, one more each time a contact is added, changed or removed. Every page gives it (`ContactPage.getSeq()`), each notice gives the one after its change (`ChangeNotice.getSeq()`), and `subscribe` with a `ContactListener` gives it at each opening of the websocket (`onSeq`). The number you hold means nothing changed; another one means: read the list again, and keep the number only if every page gave the same one. Take a notice's number only when it is yours plus one and you have read the contact again. The listener is called one call at a time; if you hand its reads to other threads, still do them one at a time, in order, so a late answer never replaces a newer one. When the number can't be read, `onSeq` isn't called: read the list, in the same order as the other reads, if it hasn't come a few seconds after `subscribe` or `onReconnect` (when the websocket is renewed, it can come before `onReconnect`).

### Call conversations

A call's conversation holds its steps, its voicemail and recordings as they happen, and the messages people write about it. Its id is a call's `getCallConversationId()`, empty when the call has none.

```java
import io.ubik.callconversation.*;

CallConversation conversation = client.callConversations().get(callConversationId);

// Newest first, 50 per page: the pages are fetched as you go, and the loop stops after the last.
for (Message message : client.callConversations().listMessages(callConversationId).iterateAll()) {
  if (message.getMessageType() == MessageType.MARKDOWN) {
    String text = (String) message.getPayload().get("markdown");
  }
}

// Follow it: a notice names the conversation, never the message; list the messages again.
Subscription subscription = client.callConversations().subscribe(callConversationId,
    new SubscriptionListener<ChangeNotice>() {
      @Override public void onUpdate(ChangeNotice notice) {
        MessageList newest = client.callConversations().listMessages(notice.getId());
      }
      @Override public void onReconnect() { /* notices may have been lost: list the messages again */ }
    });
subscription.close();
```

Reading and following need the right "Call history: Read". A page of messages leads only to older ones: for new messages, list again or subscribe. To go on later from where you stopped, keep `getNextCursor()` and pass it to `listMessages(id, cursor)`. Each message type fills its payload with its own fields; every message UBIK writes carries a `message_key`: show one message per key. A step of the call (`CALL_EVENT`) names its users, phones, extensions and IVRs in `getResourceList()`: read the one of its type, such as `getIvr()`, null when it was deleted or you can't read it. Writing messages, marking them read, reacting and inviting need a person signed in to a UBIK app, which this library can't do yet.

### Fax

```java
import io.ubik.cdr.Operator;
import io.ubik.fax.*;
import java.nio.file.Paths;

// The faxes sent in the last 31 days, newest first.
for (FaxResponse fax : client.faxes().list(Direction.SENT).iterateAll()) {
  if (fax.getStatus() == Status.FAILED) {
    FailureReason why = fax.getFailureReason();
  }
}

// Received faxes over a period of at most 93 days, oldest first.
long to = System.currentTimeMillis();
long from = to - 7L * 24 * 60 * 60 * 1000;
Page<FaxResponse> received = client.faxes().list(Direction.RECEIVED, ListFaxRequest.newBuilder()
    .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, from)
    .setCreationTimestampMilli(Operator.LESS, to)
    .setIsAscending(true)
    .build());

// One fax, and its PDF (a new link each time).
String faxId = received.getData().get(0).getId();
FaxResponse fax = client.faxes().get(faxId);
client.faxes().downloadPdf(faxId, Paths.get("fax.pdf"));
```

The API key needs the right "Fax: Read". An API key can't send a fax. A received fax appears once it is fully received.

### Billing account

```java
import io.ubik.billingaccount.*;
import io.ubik.cdr.Operator;
import java.nio.file.Paths;

// The balance now: positive, your organization owes it; negative, it has that much credit.
CustomerAccountResponse account = client.billingAccount().get();
long balanceCents = account.getBalanceCents();
long overdueCents = account.getOverdueCents();

// The entries, the latest first: invoices, payments, credits, credit notes, cancellations.
for (EntryResponse entry : client.billingAccount().listEntries(Language.EN).iterateAll()) {
  long balanceAfterCents = entry.getBalanceAfterCents();
}

// The bank transfers and cheques, and the proof of one (a new link each time).
Page<EntryResponse> payments = client.billingAccount().listEntries(Language.EN, ListEntriesRequest.newBuilder()
    .setKind(Operator.EQUAL, CustomerKind.TRANSFER, CustomerKind.CHEQUE)
    .build());
EntryResponse payment = payments.getData().get(0);
if (payment.getProof() != null) {
  String file = payment.getProof().getKind() == ProofKind.CHEQUE ? "cheque.jpg" : "notice.pdf";
  client.billingAccount().downloadPaymentProof(payment.getId(), Paths.get(file));
}
```

The API key needs the right "Billing: Read". Amounts are in cents. A proof not ready yet answers 409: try again later.

### Invoices

```java
import io.ubik.cdr.Operator;
import io.ubik.invoice.*;
import java.nio.file.Paths;

// The invoices still to pay, the latest issued first, and each one's PDF (a new link each time).
Page<InvoiceSummary> toPay = client.invoices().list(ListInvoiceRequest.newBuilder()
    .setStatus(Operator.NOT_EQUAL, InvoiceStatus.PAID)
    .build());
for (InvoiceSummary invoice : toPay.iterateAll()) {
  long owedCents = invoice.getTotalCents() - invoice.getAmountPaidCents();
  client.invoices().downloadPdf(invoice.getId(), Language.EN, Paths.get(invoice.getInvoiceNumber() + ".pdf"));
}

// The current period so far, day by day, with a forecast for the days ahead.
CurrentPeriod period = client.invoices().getCurrentPeriod("America/Toronto");
long projectedCents = period.getProjectedCents() - period.getPromotionsCents();

// When the next invoice comes, and the price of one charge.
long nextInvoice = client.invoices().getBillingSchedule().getNextInvoiceTimestampMilli();
long userCents = client.invoices().getRate("USER").getRecurring().get(0).getAmountCents();
```

The API key needs the right "Billing: Read". Amounts are in cents, before taxes on the current period. A PDF still being made answers 409: try again in a few moments. A credit note's PDF takes the two ids of its entry in `client.billingAccount().listEntries()`.

### Payments

```java
import io.ubik.payment.*;
import java.nio.file.Paths;

// Whether a card payment needs attention: a declined charge, or one the bank is still processing.
PaymentState state = client.payments().getState();
if (state.getDeclinedCharge() != null) {
  String why = state.getDeclinedCharge().getDeclineCode(); // insufficient_funds, authentication_required…
}

// The receipts of the payments, and each ready one's PDF (a new link each time).
for (ListedReceipt receipt : client.payments().listReceipts(Language.EN).iterateAll()) {
  if (receipt.getStatus() == ReceiptStatus.DONE && !receipt.getEntryId().isEmpty()) {
    client.payments().downloadReceiptPdf(receipt.getEntryId(), Language.EN, Paths.get(receipt.getReceiptNumber() + ".pdf"));
  }
}

// The payment methods, newest first: a card gives its brand, last 4 digits and expiry date.
for (PaymentMethodResponse method : client.payments().listPaymentMethods().iterateAll()) {
  boolean isDefault = method.getIsDefault();
  CreditCardInfo card = method.getCreditCardInfo(); // null for bank transfers and cheques, or when the card's details aren't available
}
```

The API key needs the right "Billing: Read". Amounts are in cents. A receipt PDF still being made answers 409: try again in a few moments. Some older card receipts have no payment id yet, and their PDF can't be downloaded with this API.

### Billing contacts

```java
import io.ubik.billingcontact.*;

// Who receives the billing emails (invoices, receipts, payment reminders), and in which language.
ContactResponse current = client.billingContacts().get();
for (Contact contact : current.getContactList()) {
  String email = contact.getEmail();
  Language language = contact.getLanguage();
}

// Replace the WHOLE list: a contact you don't send is removed. 1 to 10 different emails.
ContactResponse saved = client.billingContacts().replace(
    Contact.of("accounting@example.com", Language.EN),
    Contact.of("comptabilite@example.com", Language.FR));
```

Reading needs the right "Billing: Read"; replacing needs "Billing: Read / Write". UBIK saves each email trimmed and in lowercase, and keeps an email sent twice once. A list it refuses answers 400 with the problem named, and nothing is saved. Your organization's administrators get an email when the list changes.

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

## Upgrading to 0.7.0

`client.users()` was the login accounts people sign in to UBIK with: it is now `client.loginAccounts()`, and its types moved with it, from `io.ubik.user` to `io.ubik.loginaccount`. `client.users()` and `io.ubik.user` are now the [users](#users): the people your phones belong to, by id.

The compiler reports old code that reads what only a login account has (`getEmail()`, `getScopeList()`), or that filters or sorts on it. It can't report every case, so search your code for `users()`:

- `users().get(email)`: an email isn't a user's id, so it throws a `NotFoundException`, even when the login account exists. Code that removes someone on that exception would remove them by mistake.
- `users().search(q)` and `users().list()`: they give the people of the organization, not its login accounts. Code that counts the rows, copies them whole, or reads only `getFullname()` or `getLanguage()` still compiles.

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
