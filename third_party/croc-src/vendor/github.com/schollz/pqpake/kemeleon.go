package pqpake

import (
	"crypto/subtle"
	"errors"

	"github.com/cronokirby/saferith"
)

const polyBytes = 391

// Kemeleon.t=132, so B+t=3128 (§4.2.1). No math/big arithmetic is
// performed on secret coefficients or encoding randomness.
var qPower = func() *saferith.Modulus {
	n := new(saferith.Nat).SetUint64(1)
	q := new(saferith.Nat).SetUint64(3329)
	for range 256 {
		n.Mul(n, q, 3128)
	}
	return saferith.ModulusFromNat(n) // fixed, public 3329^256
}()
var encodingMax = func() *saferith.Nat {
	b := make([]byte, 391)
	for i := range b {
		b[i] = 255
	}
	return new(saferith.Nat).SetBytes(b)
}()

func reverse(b []byte) []byte {
	out := make([]byte, len(b))
	for i := range b {
		out[len(b)-1-i] = b[i]
	}
	return out
}

// multiplier samples exactly uniformly conditional on finding a valid candidate.
// Always examines 256 independent 133-bit candidates. The public bound is at
// least 2^132; exhausting the batch has probability <2^-256. A fixed batch
// avoids a secret-dependent rejection loop or secret-modulus arithmetic.
func (systemRandom) multiplier(_ int, max []byte) ([]byte, error) {
	draws, e := (systemRandom{}).bytes("kemeleon_m", 256*17)
	if e != nil {
		return nil, e
	}
	defer clear(draws)
	bound := new(saferith.Nat).SetBytes(max)
	out := make([]byte, 17)
	found := 0
	for j := range 256 {
		b := draws[j*17 : (j+1)*17]
		b[0] &= 31
		_, eq, lt := new(saferith.Nat).SetBytes(b).Cmp(bound)
		valid := int(eq | lt)
		take := valid & (1 - found)
		subtle.ConstantTimeCopy(take, out, b)
		found |= valid
	}
	if found != 1 {
		return nil, errors.New("pqpake: exhausted Kemeleon sampling batch")
	}
	return out, nil
}
func encodeKemeleon(ek []byte, k int, rng randomness) ([]byte, error) {
	if (k != 3 && k != 4) || len(ek) != 384*k+32 {
		return nil, ErrMessage
	}
	out := make([]byte, 0, 391*k+32)
	for index := range k {
		coeff := make([]uint16, 256)
		b := ek[index*384 : (index+1)*384]
		for j := range 128 {
			coeff[2*j] = uint16(b[3*j]) | uint16(b[3*j+1]&15)<<8
			coeff[2*j+1] = uint16(b[3*j+1]>>4) | uint16(b[3*j+2])<<4
		}
		// Accumulate base-q coefficients using fixed-width base-256 arithmetic.
		acc := make([]byte, 391)
		for j := 255; j >= 0; j-- {
			carry := uint32(coeff[j])
			for x := range acc {
				v := uint32(acc[x])*3329 + carry
				acc[x] = byte(v)
				carry = v >> 8
			}
		}
		r := new(saferith.Nat).SetBytes(reverse(acc))
		limit := new(saferith.Nat).Sub(encodingMax, r, 3128)
		max := new(saferith.Nat).Div(limit, qPower, 136)
		m, e := rng.multiplier(index, max.FillBytes(make([]byte, 17)))
		if e != nil {
			return nil, e
		}
		mn := new(saferith.Nat).SetBytes(m)
		gt, _, _ := mn.Cmp(max)
		if len(m) != 17 || gt == 1 {
			return nil, errors.New("pqpake: invalid Kemeleon randomness")
		}
		encoded := new(saferith.Nat).Mul(mn, qPower.Nat(), 3128)
		encoded.Add(encoded, r, 3128)
		out = append(out, reverse(encoded.FillBytes(make([]byte, 391)))...)
		clear(acc)
		clear(coeff)
		clear(m)
	}
	return append(out, ek[k*384:]...), nil
}
func decodeKemeleon(upk []byte, k int) ([]byte, error) {
	if (k != 3 && k != 4) || len(upk) != k*391+32 {
		return nil, ErrMessage
	}
	out := make([]byte, 0, k*384+32)
	for index := range k {
		r := append([]byte(nil), upk[index*391:(index+1)*391]...)
		var a [256]uint16
		// Dividing 256 times by q directly computes base-q digits modulo q^256.
		// Bounds and memory accesses are independent of the encoded coefficients.
		for i := range 256 {
			var rem uint32
			for j := 390; j >= 0; j-- {
				v := rem*256 + uint32(r[j])
				r[j] = byte(v / 3329)
				rem = v % 3329
			}
			a[i] = uint16(rem)
		}
		for j := range 128 {
			v, w := a[j*2], a[j*2+1]
			out = append(out, byte(v), byte(v>>8)|byte(w<<4), byte(w>>4))
		}
		clear(r)
		clear(a[:])
	}
	return append(out, upk[k*391:]...), nil
}
