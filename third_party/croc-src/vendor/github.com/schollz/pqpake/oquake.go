package pqpake

import (
	"crypto/subtle"

	"github.com/cloudflare/circl/kem"
	"github.com/cloudflare/circl/kem/mlkem/mlkem1024"
	"github.com/cloudflare/circl/kem/mlkem/mlkem768"
)

func (c config) kem() kem.Scheme {
	if c.k == 3 {
		return mlkem768.Scheme()
	}
	return mlkem1024.Scheme()
}

type oquakeState struct {
	effective, pk, msg, pub []byte
	sk                      kem.PrivateKey
}

func (s *oquakeState) clear() {
	clear(s.effective)
	clear(s.pk)
	s.effective = nil
	s.pk = nil
	s.msg = nil
	s.pub = nil
	s.sk = nil
}
func (c config) effective(p, pub, sec []byte) []byte {
	return expand(extract(p, c.label("OQUAKE-context"), lv(pub), lv(sec)), c.label("effective_PRS"), 32)
}
func oquakeInit(c config, p, pub, sec []byte, rng randomness) (*oquakeState, []byte, error) {
	eff := c.effective(p, pub, sec)
	defer clear(eff)
	seed, e := rng.bytes("keygen_seed", 64)
	if e != nil {
		clear(eff)
		return nil, nil, e
	}
	defer clear(seed)
	pk, sk := c.kem().DeriveKeyPair(seed)
	raw, e := pk.MarshalBinary()
	if e != nil {
		return nil, nil, e
	}
	defer clear(raw)
	upk, e := encodeKemeleon(raw, c.k, rng)
	if e != nil {
		return nil, nil, e
	}
	defer clear(upk)
	ut, rho := upk[:c.k*391], upk[c.k*391:]
	random, e := rng.bytes("oquake_r", 64)
	if e != nil {
		return nil, nil, e
	}
	defer clear(random)
	t := xor(ut, expand(extract(eff, c.label("OQUAKE"), rho, random), c.label("T_pad"), len(ut)))
	s := xor(random, expand(extract(eff, c.label("OQUAKE"), rho, t), c.label("s_pad"), 64))
	msg := cat(s, t, rho)
	return &oquakeState{effective: append([]byte(nil), eff...), pk: append([]byte(nil), upk...), msg: append([]byte(nil), msg...), pub: append([]byte(nil), pub...), sk: sk}, msg, nil
}
func oquakeRespond(c config, p, pub, sec, msg []byte, rng randomness) ([]byte, Result, error) {
	if len(msg) != 64+c.k*391+32 {
		return nil, Result{}, ErrMessage
	}
	s, t, rho := msg[:64], msg[64:64+c.k*391], msg[64+c.k*391:]
	eff := c.effective(p, pub, sec)
	defer clear(eff)
	random := xor(s, expand(extract(eff, c.label("OQUAKE"), rho, t), c.label("s_pad"), 64))
	defer clear(random)
	ut := xor(t, expand(extract(eff, c.label("OQUAKE"), rho, random), c.label("T_pad"), len(t)))
	defer clear(ut)
	upk := cat(ut, rho)
	defer clear(upk)
	raw, e := decodeKemeleon(upk, c.k)
	if e != nil {
		return nil, Result{}, e
	}
	defer clear(raw)
	pk, e := c.kem().UnmarshalBinaryPublicKey(raw)
	if e != nil {
		return nil, Result{}, e
	}
	seed, e := rng.bytes("encaps_m", 32)
	if e != nil {
		return nil, Result{}, e
	}
	defer clear(seed)
	ct, k, e := c.kem().EncapsulateDeterministically(pk, seed)
	if e != nil {
		return nil, Result{}, e
	}
	defer clear(k)
	prk := extract(eff, c.label("OQUAKE"), s, t, rho, upk, ct, k)
	defer clear(prk)
	h := expand(prk, c.label("confirm"), 32)
	return cat(ct, h), result(expand(prk, c.label("key"), 32), c.th("OQUAKE", pub, s, t, rho, ct, h)), nil
}
func (s *oquakeState) finish(c config, msg []byte, rng randomness) (Result, error) {
	if len(msg) != c.ctSize()+32 {
		return Result{}, ErrMessage
	}
	ct, h := msg[:c.ctSize()], msg[c.ctSize():]
	x, t, rho := s.msg[:64], s.msg[64:64+c.k*391], s.msg[64+c.k*391:]
	th := c.th("OQUAKE", s.pub, x, t, rho, ct, h)
	// Always obtain a fallback key and derive both candidates, so a correct-length
	// bad confirmation has the same control flow as a valid one (§6.3).
	fallback, e := rng.bytes("random_key", 32)
	if e != nil {
		return Result{}, e
	}
	defer clear(fallback)
	k, e := c.kem().Decapsulate(s.sk, ct)
	if e != nil {
		return result(fallback, th), nil
	}
	defer clear(k)
	prk := extract(s.effective, c.label("OQUAKE"), x, t, rho, s.pk, ct, k)
	defer clear(prk)
	want := expand(prk, c.label("confirm"), 32)
	defer clear(want)
	key := expand(prk, c.label("key"), 32)
	defer clear(key)
	subtle.ConstantTimeCopy(1-subtle.ConstantTimeCompare(h, want), key, fallback)
	return result(key, th), nil
}
