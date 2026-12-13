# pqpake

Experimental Go and [native TypeScript](typescript/README.md) implementations of the **symmetric** password-authenticated
key exchanges in [`draft-vos-cfrg-pqpake-04`](https://www.ietf.org/archive/id/draft-vos-cfrg-pqpake-04.txt),
published November 17, 2026. It includes the P-384/ML-KEM-1024 hybrid intended
for experiments with croc. It is a standalone package; it does not change croc.

**Unaudited research software. Do not use it to protect real secrets yet.**
Matching test vectors establish functional compatibility, not a security proof,
side-channel audit, or production readiness. The underlying draft is an
individual Internet-Draft, not an IETF standard.

## Native TypeScript and browsers

The [TypeScript package](typescript/README.md) supports the same five suites
without WebAssembly or a Go runtime. It has a self-contained browser ESM
bundle, TypeScript declarations, shared draft vectors, Go interoperability
tests in both roles, and Chromium/Firefox/WebKit page and Worker tests.
It is experimental and does not carry a constant-time guarantee.

```sh
npm ci
npm test
npm run test:browser
```

## Install

Go applications can use `github.com/schollz/pqpake` at tag `v0.1.0`.
The npm package is `@schollz/pqpake`, version `0.1.0`, published under the
`experimental` dist-tag. Browser applications can also install the same source
directly from GitHub:

```sh
npm install 'github:schollz/pqpake#v0.1.0'
```

Git installs run `prepare` to build the JavaScript and declarations. Registry
packages include those artifacts, so consumers do not need a TypeScript toolchain.
For repeatable application builds, pin a release or full commit hash. See the
[TypeScript documentation](typescript/README.md) for the API and Worker usage.

## Configurations

| Go suite | Draft identifier | Message sizes, bytes |
| --- | --- | --- |
| `OQUAKE1024` | `oquake-mlbuaskem1024` | 1660 / 1600 |
| `OQUAKE768` | `oquake-mlbuaskem768` | 1269 / 1120 |
| `CPaceOQUAKEX25519MLKEM1024` | `cpaceoquake-x25519-mlbuaskem1024` | 34 / 1694 / 1600 |
| `CPaceOQUAKEX25519MLKEM768` | `cpaceoquake-x25519-mlbuaskem768` | 34 / 1303 / 1120 |
| `CPaceOQUAKEP384MLKEM1024` | `cpaceoquake-p384-mlbuaskem1024` | 99 / 1759 / 1600 |

The augmented account-login protocols (`OQUAKE+` and `CPaceOQUAKE+`) are outside
this package's peer-to-peer scope. There is no default suite, protocol
negotiation, network transport, or downgrade fallback.

## Using the hybrid exchange

Go 1.27.4 or newer is required by the pinned module dependencies.

```go
suite := pqpake.CPaceOQUAKEP384MLKEM1024
context, err := pqpake.EncodePublicContext(sessionID, receiverID, senderID)
// Check err. Both peers use exactly the same context and ordered identities.

initiator, msg1, err := suite.Start(code, context, nil)
// Check err; send msg1 to the responder.
defer initiator.Destroy()

responder, msg2, err := suite.Respond(code, context, nil, msg1)
// Check err; send msg2 to the initiator.
defer responder.Destroy()

initiatorResult, msg3, err := initiator.Finish(msg2)
// Check err; send msg3 to the responder.
responderResult, err := responder.Finish(msg3)
// Check err; perform mutual confirmation of the FINAL key before using it.
```

This abbreviated sketch shows both peers in one place. The executable
[`example_test.go`](example_test.go) checks every error and demonstrates final
key confirmation. Each peer runs only its own half over the application's
transport. Passwords and contexts are copied at initiation; returned messages
can be sent without retaining the caller's buffers. `Finish` consumes state,
even on error. `Destroy` is idempotent and may cancel an unfinished exchange.

For standalone OQUAKE there are two messages: `Initiator.Finish(msg2)` returns
a nil third message, and `Responder.Finish(nil)` releases the responder's
provisional result. That result can be retrieved immediately after `Respond`.

### Authentication and application responsibilities

- A nil `Finish` error **does not authenticate the peer**. Following §6.3,
  a password or OQUAKE confirmation mismatch produces a random, unrelated key.
  Both peers must demonstrate possession of the **final** session key. Use
  role-specific, domain-separated confirmation keys bound to the transcript,
  and complete both checks before sending application secrets.
- Never expose, confirm, or encrypt data with the intermediate CPace key. It is
  an opaque input to OQUAKE in the sequential construction.
- `Result.TranscriptHash` is public session-binding material, not a secret key
  or a proof of authentication. Derive separate traffic and confirmation keys
  from the final key; do not use a confirmation key for file encryption.
- Share the password over an appropriate independent channel. Choose unique
  session identifiers and consistent initiator/responder identities. Apply
  online guessing limits and your own password/code policy.
- Authenticate suite selection in the surrounding protocol, or select a fixed
  suite out of band. Message lengths do not negotiate a suite.
- Public and secret contexts are each limited to 65535 bytes by the draft's
  two-byte length encoding. The public-context helper includes four-byte
  field lengths as required by Appendix C.1. Nil raw context and the helper's
  encoding of three empty fields are different byte strings.

## Construction and timing

ML-KEM-768/1024 comes from pinned CIRCL implementations. The package implements
ML-BUA-sKEM with the §4.2.1 Kemeleon encoding (`t=132`); ordinary ML-KEM key
serialization is not substituted for uniform key encoding. The public rho
part is left unmasked, preserving the draft's Tempo fix.

The Kemeleon coefficient conversion has fixed loop bounds. Fixed-capacity
`saferith` arithmetic handles the remaining encoding arithmetic and the
password-derived P-384 field elements. X25519 uses `crypto/ecdh`, with
Elligator 2 field arithmetic from `filippo.io/edwards25519/field`. P-384 uses
RFC 9380's nonuniform SSWU mapping and `filippo.io/nistec` scalar multiplication.

Kemeleon samples its multiplier uniformly with a fixed batch of 256 candidates
and constant-time selection of the first valid one. This avoids a loop whose
iteration count depends on the hidden coefficient vector. Failure to find a
candidate is reported as an entropy/sampling error; its probability is below
2^-256 per polynomial. Deterministic randomness is internal to tests and is
not exposed through the public API.

These choices are intended to avoid secret-dependent control flow. They have
**not** been independently audited, and Go/compiler/runtime behavior has not
been certified constant-time. Managed memory also prevents a guarantee of
secret erasure: `Destroy` clears owned byte buffers and releases references,
but cannot erase every backend object, stack copy, or allocation.

The draft's §11 also describes unresolved quantum-model proof and identity
questions. This implementation makes no stronger security claim than that
work in progress.

## Verification and provenance

```sh
go test ./...
go test -race ./...
go vet ./...
go mod verify
go test -run '^$' -fuzz '^FuzzKemeleonBinary$' -fuzztime=15s -parallel=2
go test -run '^$' -fuzz '^FuzzRespond$' -fuzztime=15s -parallel=2
go test -run '^$' -fuzz '^FuzzFinish$' -fuzztime=15s -parallel=2
```

Tests run offline after fetching Go dependencies. Archived specifications,
reference vector files, source URLs, upstream commits, and SHA-256 digests are
recorded in [`spec/sources.json`](spec/sources.json). The reference source is
pinned to the `draft-vos-cfrg-pqpake-04` tag at
`1d8cc01e56dfe3d92a6d768aaa720a4615bb305f`.

The suite verifies every published message, final key and transcript, and the
available intermediate values for the draft's **OQUAKE-1024 and
CPaceOQUAKE-X25519/1024** vectors. Both ML-BUA-sKEM parameter-set vectors are
also checked. A provenance test checks those expected values against the
archived draft text, so newer editor-copy vectors cannot silently replace them.

The draft provides no end-to-end P-384 hybrid vector. Its P-384 generator,
public points, shared coordinates and CPace key calculation are checked
against the independent CPace reference vectors, then the complete P-384
hybrid is exercised with fresh randomness. Tests also cover every supported
suite, mismatched passwords/contexts, malformed messages, invalid points,
confirmation tampering, entropy failure, concurrent state consumption and
state reuse. These additional tests are distinguished from published vectors.

Fuzz targets check message parsing, state handling and the property that every
correct-length Kemeleon encoding decodes to a valid ML-KEM encapsulation key.
