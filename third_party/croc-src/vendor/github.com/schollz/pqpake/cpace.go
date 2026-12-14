package pqpake

import (
	"crypto"
	"crypto/ecdh"
	"crypto/sha512"
	"encoding/binary"
	"errors"

	"filippo.io/edwards25519/field"
	"filippo.io/nistec"
	"github.com/cloudflare/circl/expander"
	"github.com/cronokirby/saferith"
)

func leb(b []byte) []byte { return append(binary.AppendUvarint(nil, uint64(len(b))), b...) }
func lvcat(fs ...[]byte) []byte {
	var out []byte
	for _, f := range fs {
		out = append(out, leb(f)...)
	}
	return out
}
func generatorString(dsi, p, sec, pub []byte) []byte {
	pad := 128 - 1 - len(leb(p)) - len(leb(dsi))
	if pad < 0 {
		pad = 0
	}
	return lvcat(dsi, p, make([]byte, pad), sec, pub)
}
func (c config) dsi() []byte {
	if c.pointSize == 32 {
		return []byte("CPace255")
	}
	return []byte("CPaceP384_XMD:SHA-384_SSWU_NU_")
}
func (c config) hash(b []byte) []byte {
	if c.pointSize == 32 {
		h := sha512.Sum512(b)
		return h[:]
	}
	h := sha512.Sum384(b)
	return h[:]
}
func (c config) generator(p, pub, sec []byte) ([]byte, error) {
	str := generatorString(c.dsi(), p, sec, pub)
	defer clear(str)
	if c.pointSize == 32 {
		digest := sha512.Sum512(str)
		u, _ := new(field.Element).SetBytes(digest[:32])
		defer clear(digest[:])
		one := new(field.Element).One()
		two := new(field.Element).Add(one, one)
		a := new(field.Element).Mult32(one, 486662)
		denom := new(field.Element).Square(u)
		denom.Multiply(denom, two).Add(denom, one).Invert(denom)
		v := new(field.Element).Multiply(a, denom)
		v.Negate(v)
		gx := new(field.Element).Square(v)
		gx.Multiply(gx, v)
		av2 := new(field.Element).Square(v)
		av2.Multiply(av2, a)
		gx.Add(gx, av2).Add(gx, v)
		_, square := new(field.Element).SqrtRatio(gx, one)
		other := new(field.Element).Negate(v)
		other.Subtract(other, a)
		return new(field.Element).Select(v, other, square).Bytes(), nil
	}
	return p384Generator(str)
}
func (c config) cpaceInit(p, pub, sec []byte, rng randomness, label string) ([]byte, []byte, error) {
	g, e := c.generator(p, pub, sec)
	if e != nil {
		return nil, nil, e
	}
	n := 32
	if c.pointSize == 97 {
		n = 48
	}
	// Rejection depends only on independent fresh scalar randomness, not the
	// password. The chance of rejecting a 384-bit value is less than 2^-190.
	for {
		scalar, e := rng.bytes(label, n)
		if e != nil {
			return nil, nil, e
		}
		if c.pointSize == 97 {
			sn := new(saferith.Nat).SetBytes(scalar)
			_, _, lt := sn.Cmp(p384Order.Nat())
			if lt == 0 || sn.EqZero() == 1 {
				clear(scalar)
				continue
			}
		}
		point, e := c.multiply(scalar, g, false)
		if e != nil {
			clear(scalar)
			return nil, nil, e
		}
		return scalar, point, nil
	}
}
func (c config) multiply(scalar, point []byte, shared bool) ([]byte, error) {
	if c.pointSize == 32 {
		priv, e := ecdh.X25519().NewPrivateKey(scalar)
		if e != nil {
			return nil, ErrPoint
		}
		pub, e := ecdh.X25519().NewPublicKey(point)
		if e != nil {
			return nil, ErrPoint
		}
		k, e := priv.ECDH(pub)
		if e != nil {
			return nil, ErrPoint
		}
		return k, nil
	}
	if len(point) != 97 || point[0] != 4 {
		return nil, ErrPoint
	}
	p, e := nistec.NewP384Point().SetBytes(point)
	if e != nil {
		return nil, ErrPoint
	}
	q, e := nistec.NewP384Point().ScalarMult(p, scalar)
	if e != nil {
		return nil, ErrPoint
	}
	if shared {
		b, e := q.BytesX()
		if e != nil {
			return nil, ErrPoint
		}
		return b, nil
	}
	b := q.Bytes()
	if len(b) != 97 {
		return nil, ErrPoint
	}
	return b, nil
}
func (c config) cpaceFinish(scalar, peer, ya, yb, pub []byte) ([]byte, []byte, error) {
	k, e := c.multiply(scalar, peer, true)
	if e != nil {
		return nil, nil, e
	}
	defer clear(k)
	isk := c.hash(cat(lvcat(cat(c.dsi(), []byte("_ISK")), pub, k), lvcat(ya, nil), lvcat(yb, nil)))
	return isk, c.th("CPace", pub, ya, yb), nil
}

func natHex(s string) *saferith.Nat {
	n, e := new(saferith.Nat).SetHex(s)
	if e != nil {
		panic(e)
	}
	return n
}

var p384Prime = saferith.ModulusFromNat(natHex("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFFFF0000000000000000FFFFFFFF"))
var p384Order = saferith.ModulusFromNat(natHex("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFC7634D81F4372DDF581A0DB248B0A77AECEC196ACCC52973"))
var p384B = natHex("B3312FA7E23EE7E4988E056BE3F82D19181D9C6EFE8141120314088F5013875AC656398D8A2ED19D2A85C8EDD3EC2AEF")
var p384SqrtExponent = natHex("3FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFBFFFFFFFC00000000000000040000000")

func fadd(a, b *saferith.Nat) *saferith.Nat { return new(saferith.Nat).ModAdd(a, b, p384Prime) }
func fmul(a, b *saferith.Nat) *saferith.Nat { return new(saferith.Nat).ModMul(a, b, p384Prime) }
func fneg(a *saferith.Nat) *saferith.Nat    { return new(saferith.Nat).ModNeg(a, p384Prime) }
func finv(a *saferith.Nat) *saferith.Nat    { return new(saferith.Nat).ModInverse(a, p384Prime) }
func fsqrt(a *saferith.Nat) (*saferith.Nat, saferith.Choice) {
	r := new(saferith.Nat).Exp(a, p384SqrtExponent, p384Prime)
	return r, fmul(r, r).Eq(a)
}
func p384Generator(str []byte) ([]byte, error) {
	// RFC 9380 encode_to_curve, P384_XMD:SHA-384_SSWU_NU_. All arithmetic
	// on the password-derived field element uses fixed-capacity saferith Nats.
	uniform := expander.NewExpanderMD(crypto.SHA384, []byte("CPaceP384_XMD:SHA-384_SSWU_NU__DST")).Expand(str, 72)
	defer clear(uniform)
	u := new(saferith.Nat).Mod(new(saferith.Nat).SetBytes(uniform), p384Prime)
	one := new(saferith.Nat).SetUint64(1)
	a := fneg(new(saferith.Nat).SetUint64(3))
	z := fneg(new(saferith.Nat).SetUint64(12))
	zu2 := fmul(z, fmul(u, u))
	denom := fadd(fmul(zu2, zu2), zu2)
	inv := finv(denom)
	x1 := fmul(fmul(fneg(p384B), finv(a)), fadd(one, inv))
	exceptional := fmul(p384B, finv(fmul(z, a)))
	x1.CondAssign(denom.EqZero(), exceptional)
	gx := func(x *saferith.Nat) *saferith.Nat { return fadd(fadd(fmul(fmul(x, x), x), fmul(a, x)), p384B) }
	y1, square := fsqrt(gx(x1))
	x2 := fmul(zu2, x1)
	y2, _ := fsqrt(gx(x2))
	x2.CondAssign(square, x1)
	y2.CondAssign(square, y1)
	ub := u.FillBytes(make([]byte, 48))
	yb := y2.FillBytes(make([]byte, 48))
	neg := fneg(y2)
	y2.CondAssign(saferith.Choice((ub[47]^yb[47])&1), neg)
	out := append([]byte{4}, x2.FillBytes(make([]byte, 48))...)
	out = append(out, y2.FillBytes(make([]byte, 48))...)
	if _, e := nistec.NewP384Point().SetBytes(out); e != nil {
		return nil, errors.New("pqpake: internal SSWU mapping failure")
	}
	return out, nil
}
