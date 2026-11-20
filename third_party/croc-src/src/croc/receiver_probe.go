package croc

import (
	"encoding/json"
	"fmt"
	"time"

	"github.com/schollz/croc/v11/src/comm"
	log "github.com/schollz/croc/v11/src/logger"
	"github.com/schollz/croc/v11/src/pakekey"
	"github.com/schollz/pake/v3"
)

// requestLocalIPs proves that a sender knows the code before a candidate relay
// is selected. An authenticated empty endpoint list is also a valid proof.
func (c *Client) requestLocalIPs(conn *comm.Comm, readFrame func(*comm.Comm) ([]byte, error)) (ips []string, err error) {
	var A *pake.Pake
	var data []byte
	A, err = pakekey.Init(
		[]byte(c.pakePassphrase),
		0,
		c.Options.Curve,
		pakekey.PurposeLocalProbe,
		c.Options.RoomName,
	)
	if err != nil {
		return nil, err
	}
	initiator := A.Bytes()
	dataMessage := SimpleMessage{
		Bytes:      initiator,
		Kind:       "pake1",
		Version:    pakekey.ProtocolVersion,
		Curve:      c.Options.Curve,
		ProbeDrain: true,
	}
	data, _ = json.Marshal(dataMessage)
	if err = conn.Send(data); err != nil {
		log.Errorf("dataMessage send error: %v", err)
		return
	}
	data, err = readFrame(conn)
	if err != nil {
		return
	}
	var reply SimpleMessage
	err = json.Unmarshal(data, &reply)
	if err == nil && reply.Kind == "no-local" {
		return nil, errLocalProbeDeclined
	}
	if err != nil || reply.Kind != "pake2" {
		log.Debugf("received invalid local PAKE response (%d bytes)", len(data))
		return nil, fmt.Errorf("reply %s pake failed", ipRequest)
	}
	if reply.Version != pakekey.ProtocolVersion {
		return nil, incompatiblePakeVersionError{got: reply.Version}
	}
	if reply.Curve != c.Options.Curve {
		return nil, fmt.Errorf("local PAKE curve changed from %s to %s", c.Options.Curve, reply.Curve)
	}
	if len(reply.Bytes2) != pakekey.SaltSize {
		return nil, fmt.Errorf("invalid local PAKE salt length %d", len(reply.Bytes2))
	}
	err = A.Update(reply.Bytes)
	if err != nil {
		return
	}
	var sharedKey []byte
	sharedKey, err = A.SessionKey()
	if err != nil {
		return
	}
	keys, err := pakekey.Derive(sharedKey, pakekey.Context{
		Purpose:   pakekey.PurposeLocalProbe,
		Room:      c.Options.RoomName,
		Curve:     c.Options.Curve,
		Initiator: initiator,
		Responder: reply.Bytes,
		Salt:      reply.Bytes2,
	})
	if err != nil {
		return nil, err
	}
	kA := keys.EncryptionKey

	// secure ipRequest
	data, err = encryptLocalProbePayload(kA, ipRequest)
	if err != nil {
		return
	}
	log.Debug("sending ips?")
	if err = conn.Send(data); err != nil {
		log.Errorf("ips send error: %v", err)
		return
	}
	data, err = readFrame(conn)
	if err != nil {
		return
	}
	data, err = decryptLocalProbePayload(kA, data)
	if err != nil {
		return
	}
	log.Debugf("received encrypted local endpoint list (%d bytes)", len(data))
	if err = json.Unmarshal(data, &ips); err != nil {
		log.Debugf("ips unmarshal error: %v", err)
	}
	return
}

// Older receivers abandon this probe after 500 ms and start the transfer
// handshake immediately. If that handshake arrives, suppress the probe reply
// so the receiver never feeds a late JSON frame to its transfer decoder.
func deferLocalProbeReply(conn *comm.Comm, payload []byte) func() {
	done := make(chan struct{})
	timer := time.AfterFunc(900*time.Millisecond, func() {
		defer close(done)
		if err := conn.Send(payload); err != nil {
			conn.Close()
		}
	})
	return func() {
		if !timer.Stop() {
			<-done
		}
	}
}
