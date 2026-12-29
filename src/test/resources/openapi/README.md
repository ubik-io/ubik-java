# Public OpenAPI files

Copies of the OpenAPI files the developer site publishes (<https://ubik.io/en/developers/>). The tests check every request this library sends against them, and the test servers answer with their examples.

| File | API | Published at |
|---|---|---|
| audio-files.yaml | UBIK API audio files | <https://ubik.io/developers/openapi/audio-files.yaml> |
| authentication.yaml | UBIK API authentication | <https://ubik.io/developers/openapi/authentication.yaml> |
| billing-account.yaml | UBIK API billing account | <https://ubik.io/developers/openapi/billing-account.yaml> |
| billing-contacts.yaml | UBIK API billing contacts | <https://ubik.io/developers/openapi/billing-contacts.yaml> |
| billing-invoices.yaml | UBIK API invoices | <https://ubik.io/developers/openapi/billing-invoices.yaml> |
| billing-payments.yaml | UBIK API payments | <https://ubik.io/developers/openapi/billing-payments.yaml> |
| call-conversations.yaml | UBIK API call conversations | <https://ubik.io/developers/openapi/call-conversations.yaml> |
| call-history.yaml | UBIK API call history | <https://ubik.io/developers/openapi/call-history.yaml> |
| contacts.yaml | UBIK API contacts | <https://ubik.io/developers/openapi/contacts.yaml> |
| extensions.yaml | UBIK API extensions | <https://ubik.io/developers/openapi/extensions.yaml> |
| fax.yaml | UBIK API Fax | <https://ubik.io/developers/openapi/fax.yaml> |
| files.yaml | UBIK API files | <https://ubik.io/developers/openapi/files.yaml> |
| music-on-hold.yaml | UBIK API music on hold | <https://ubik.io/developers/openapi/music-on-hold.yaml> |
| organization.yaml | UBIK API organization | <https://ubik.io/developers/openapi/organization.yaml> |
| phone-numbers.yaml | UBIK API phone numbers | <https://ubik.io/developers/openapi/phone-numbers.yaml> |
| phone-system-users.yaml | UBIK API users (of the phone system; the login accounts are in authentication.yaml) | <https://ubik.io/developers/openapi/phone-system-users.yaml> |
| phones.yaml | UBIK API phones | <https://ubik.io/developers/openapi/phones.yaml> |
| virtual-receptionists.yaml | UBIK API virtual receptionists | <https://ubik.io/developers/openapi/virtual-receptionists.yaml> |
| webhooks.yaml | UBIK webhooks | <https://ubik.io/developers/openapi/webhooks.yaml> |

The API drift workflow runs the tests against the published files every day. When a file changes, copy the new version here and run `./mvnw verify`.

