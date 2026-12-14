// Package pqpake implements the symmetric PAKEs of
// draft-vos-cfrg-pqpake-04. This experimental implementation is unaudited.
//
// A successful exchange produces matching keys only when both parties use the
// same password and contexts. Applications MUST confirm possession of the final
// key before releasing data or treating a peer as authenticated. Finish deliberately
// returns an unrelated key on password/confirmation mismatch (§6.3), not an
// authentication error. Never confirm the intermediate CPace key.
package pqpake

import (
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha256"
	"encoding/binary"
	"encoding/hex"
	"errors"
	"io"
	"sync"
)

// Revision is the exact protocol revision implemented by this package.
const Revision = "draft-vos-cfrg-pqpake-04"

// Suite identifies a fixed configuration from §9. It is not a curve selector.
type Suite uint8

const (
	OQUAKE1024 Suite = iota + 1
	OQUAKE768
	CPaceOQUAKEX25519MLKEM1024
	CPaceOQUAKEX25519MLKEM768
	CPaceOQUAKEP384MLKEM1024
)

var (
	ErrSuite   = errors.New("pqpake: unsupported suite")
	ErrMessage = errors.New("pqpake: invalid message encoding")
	ErrContext = errors.New("pqpake: context exceeds 65535 bytes")
	ErrPoint   = errors.New("pqpake: invalid CPace point")
	ErrState   = errors.New("pqpake: state already consumed or destroyed")
)

type config struct {
	name         string
	dst          []byte
	k, pointSize int
}

func (s Suite) config() (config, error) {
	var name, dst string
	k, ps := 4, 0
	switch s {
	case OQUAKE1024:
		name = "oquake-mlbuaskem1024"
		dst = "601ed384c5775ddd3021f51a4660fff24bf4eaa7845a958b2cade75289d184cd"
	case OQUAKE768:
		name = "oquake-mlbuaskem768"
		k = 3
		dst = "ca45261d9fe329b856389ebbf7f37ffa76c0034d8fc356454e1291d7d23e2045"
	case CPaceOQUAKEX25519MLKEM1024:
		name = "cpaceoquake-x25519-mlbuaskem1024"
		ps = 32
		dst = "443e3089985f0f8dddfb20cc5e8618f447bdcfe6dd39abb23911cd784c075120"
	case CPaceOQUAKEX25519MLKEM768:
		name = "cpaceoquake-x25519-mlbuaskem768"
		k = 3
		ps = 32
		dst = "c2ef9d7f73324735ec5614f331fa49c86c05be3430996c46816fca59d778380b"
	case CPaceOQUAKEP384MLKEM1024:
		name = "cpaceoquake-p384-mlbuaskem1024"
		ps = 97
		dst = "1c8604e01071bc2bee8e4132399ded88a9f83c23ed8ab7130d2d2e0b597c0fb5"
	default:
		return config{}, ErrSuite
	}
	d, _ := hex.DecodeString(dst)
	return config{name, d, k, ps}, nil
}
func (s Suite) String() string {
	c, e := s.config()
	if e != nil {
		return "unsupported"
	}
	return c.name
}

// MessageSizes returns the exact wire lengths of messages 1, 2, and 3.
// Standalone OQUAKE has no third message.
func (s Suite) MessageSizes() (int, int, int, error) {
	c, e := s.config()
	if e != nil {
		return 0, 0, 0, e
	}
	init, resp := 64+c.k*391+32, c.ctSize()+32
	if c.pointSize == 0 {
		return init, resp, 0, nil
	}
	return c.pointSize + 2, c.pointSize + 2 + init, resp, nil
}
func (c config) ctSize() int {
	if c.k == 3 {
		return 1088
	}
	return 1568
}

// Result contains the final session key and transcript hash. Neither the
// transcript hash nor the absence of an error authenticates the peer.
type Result struct {
	Key            [32]byte
	TranscriptHash [32]byte
}

func result(key, th []byte) Result {
	var r Result
	copy(r.Key[:], key)
	copy(r.TranscriptHash[:], th)
	return r
}

// EncodePublicContext implements Appendix C.1's four-byte length prefixes.
// Order the identifiers consistently (initiator, responder) at both peers.
// The returned context must fit within 65535 bytes when used with a PAKE.
func EncodePublicContext(sessionID, initiatorID, responderID []byte) ([]byte, error) {
	total := uint64(len(sessionID)) + uint64(len(initiatorID)) + uint64(len(responderID)) + 12
	if total > 65535 {
		return nil, ErrContext
	}
	out := make([]byte, 0, int(total))
	for _, f := range [][]byte{sessionID, initiatorID, responderID} {
		out = binary.BigEndian.AppendUint32(out, uint32(len(f)))
		out = append(out, f...)
	}
	return out, nil
}
func validateContext(pub, sec []byte) error {
	if len(pub) > 65535 || len(sec) > 65535 {
		return ErrContext
	}
	return nil
}
func cat(fs ...[]byte) []byte {
	n := 0
	for _, f := range fs {
		n += len(f)
	}
	r := make([]byte, 0, n)
	for _, f := range fs {
		r = append(r, f...)
	}
	return r
}
func lv(b []byte) []byte { return append(binary.BigEndian.AppendUint16(nil, uint16(len(b))), b...) }
func extract(salt []byte, fs ...[]byte) []byte {
	h := hmac.New(sha256.New, salt)
	for _, f := range fs {
		h.Write(f)
	}
	return h.Sum(nil)
}
func expand(prk, info []byte, n int) []byte {
	out := make([]byte, 0, n+32)
	var prev []byte
	for ctr := byte(1); len(out) < n; ctr++ {
		h := hmac.New(sha256.New, prk)
		h.Write(prev)
		h.Write(info)
		h.Write([]byte{ctr})
		prev = h.Sum(nil)
		out = append(out, prev...)
	}
	return out[:n]
}
func (c config) label(s string) []byte { return cat(c.dst, []byte(s)) }
func (c config) th(label string, fs ...[]byte) []byte {
	var fields []byte
	for _, f := range fs {
		fields = append(fields, lv(f)...)
	}
	return extract(c.label("TH-"+label), fields)
}
func xor(a, b []byte) []byte {
	out := make([]byte, len(a))
	for i := range a {
		out[i] = a[i] ^ b[i]
	}
	return out
}

// randomness is intentionally internal: callers cannot accidentally reuse
// deterministic seeds. Tests replay the draft's labeled random draws.
type randomness interface {
	bytes(string, int) ([]byte, error)
	multiplier(int, []byte) ([]byte, error)
}
type systemRandom struct{}

func (systemRandom) bytes(_ string, n int) ([]byte, error) {
	b := make([]byte, n)
	_, e := io.ReadFull(rand.Reader, b)
	return b, e
}

// Initiator owns a single handshake. Finish or Destroy consumes it, even on
// malformed input. Methods may be called concurrently; only one can consume it.
type Initiator struct {
	mu                           sync.Mutex
	c                            config
	used                         bool
	password, pub, scalar, point []byte
	oq                           *oquakeState
	rng                          randomness
}

// Responder owns a single handshake, with the same consumption rules.
type Responder struct {
	mu         sync.Mutex
	c          config
	used       bool
	key1       []byte
	oq         *oquakeState
	standalone *Result
	rng        randomness
}

// Start creates a fresh initiator and message 1. Contexts and password are copied.
func (s Suite) Start(password, publicContext, secretContext []byte) (*Initiator, []byte, error) {
	return s.start(password, publicContext, secretContext, systemRandom{})
}
func (s Suite) start(p, pub, sec []byte, rng randomness) (*Initiator, []byte, error) {
	c, e := s.config()
	if e != nil {
		return nil, nil, e
	}
	if e = validateContext(pub, sec); e != nil {
		return nil, nil, e
	}
	i := &Initiator{c: c, password: append([]byte(nil), p...), pub: append([]byte(nil), pub...), rng: rng}
	if c.pointSize == 0 {
		i.oq, p, e = oquakeInit(c, p, pub, sec, rng)
		if e != nil {
			i.Destroy()
			return nil, nil, e
		}
		return i, p, nil
	}
	i.scalar, i.point, e = c.cpaceInit(p, pub, sec, rng, "cpace_ya")
	if e != nil {
		i.Destroy()
		return nil, nil, e
	}
	return i, lv(i.point), nil
}

// Respond creates a fresh responder and message 2. For standalone OQUAKE,
// call responder.Finish(nil) to obtain its provisional result.
func (s Suite) Respond(password, publicContext, secretContext, message1 []byte) (*Responder, []byte, error) {
	return s.respond(password, publicContext, secretContext, message1, systemRandom{})
}
func (s Suite) respond(p, pub, sec, msg []byte, rng randomness) (*Responder, []byte, error) {
	c, e := s.config()
	if e != nil {
		return nil, nil, e
	}
	if e = validateContext(pub, sec); e != nil {
		return nil, nil, e
	}
	r := &Responder{c: c, rng: rng}
	if c.pointSize == 0 {
		var res Result
		var out []byte
		out, res, e = oquakeRespond(c, p, pub, sec, msg, rng)
		if e != nil {
			return nil, nil, e
		}
		r.standalone = &res
		return r, out, nil
	}
	if len(msg) != c.pointSize+2 || int(binary.BigEndian.Uint16(msg[:2])) != c.pointSize {
		return nil, nil, ErrMessage
	}
	sk, point, e := c.cpaceInit(p, pub, sec, rng, "cpace_yb")
	if e != nil {
		return nil, nil, e
	}
	defer clear(sk)
	key1, th1, e := c.cpaceFinish(sk, msg[2:], msg[2:], point, pub)
	if e != nil {
		return nil, nil, e
	}
	r.key1 = key1
	var out []byte
	r.oq, out, e = oquakeInit(c, p, th1, key1, rng)
	if e != nil {
		r.Destroy()
		return nil, nil, e
	}
	return r, cat(lv(point), out), nil
}

// Finish consumes the initiator, returning a provisional result and message 3
// (nil for standalone OQUAKE). A wrong password produces an unrelated key.
func (i *Initiator) Finish(message2 []byte) (Result, []byte, error) {
	i.mu.Lock()
	defer i.mu.Unlock()
	if i.used || i.rng == nil {
		return Result{}, nil, ErrState
	}
	i.used = true
	defer i.clear()
	if i.c.pointSize == 0 {
		r, e := i.oq.finish(i.c, message2, i.rng)
		return r, nil, e
	}
	c := i.c
	n := c.pointSize + 2
	if len(message2) != n+64+c.k*391+32 || int(binary.BigEndian.Uint16(message2[:2])) != c.pointSize {
		return Result{}, nil, ErrMessage
	}
	key1, th1, e := c.cpaceFinish(i.scalar, message2[2:n], i.point, message2[2:n], i.pub)
	if e != nil {
		return Result{}, nil, e
	}
	defer clear(key1)
	out, r, e := oquakeRespond(c, i.password, th1, key1, message2[n:], i.rng)
	if e != nil {
		return Result{}, nil, e
	}
	return c.combine(key1, r), out, nil
}

// Finish consumes the responder. message3 must be nil for standalone OQUAKE.
func (r *Responder) Finish(message3 []byte) (Result, error) {
	r.mu.Lock()
	defer r.mu.Unlock()
	if r.used || r.rng == nil {
		return Result{}, ErrState
	}
	r.used = true
	defer r.clear()
	if r.standalone != nil {
		if len(message3) != 0 {
			return Result{}, ErrMessage
		}
		return *r.standalone, nil
	}
	oq, e := r.oq.finish(r.c, message3, r.rng)
	if e != nil {
		return Result{}, e
	}
	return r.c.combine(r.key1, oq), nil
}
func (c config) combine(key1 []byte, r Result) Result {
	p := extract(r.Key[:], c.label("CPaceOQUAKE"), r.TranscriptHash[:], key1)
	defer clear(p)
	defer clear(r.Key[:])
	return result(expand(p, c.label("key"), 32), r.TranscriptHash[:])
}
func (i *Initiator) clear() {
	clear(i.password)
	clear(i.scalar)
	if i.oq != nil {
		i.oq.clear()
	}
	i.password = nil
	i.scalar = nil
	i.pub = nil
	i.point = nil
	i.oq = nil
	i.rng = nil
}
func (r *Responder) clear() {
	clear(r.key1)
	r.key1 = nil
	if r.oq != nil {
		r.oq.clear()
	}
	r.oq = nil
	if r.standalone != nil {
		clear(r.standalone.Key[:])
	}
	r.standalone = nil
	r.rng = nil
}

// Destroy releases state and makes it unusable. Erasure in Go is best-effort.
func (i *Initiator) Destroy() { i.mu.Lock(); defer i.mu.Unlock(); i.used = true; i.clear() }

// Destroy releases state and makes it unusable. Erasure in Go is best-effort.
func (r *Responder) Destroy() { r.mu.Lock(); defer r.mu.Unlock(); r.used = true; r.clear() }
