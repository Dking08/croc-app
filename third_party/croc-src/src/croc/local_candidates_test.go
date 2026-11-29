package croc

import (
	"slices"
	"testing"
)

func TestPreferHomeNetwork(t *testing.T) {
	ips := []string{"169.254.220.69", "fd7a:115c:a1e0::f101:1d88", "100.71.29.14", "2001:db8::5", "192.168.8.163", "172.17.128.1"}
	preferHomeNetwork(ips)
	want := []string{"192.168.8.163", "172.17.128.1", "2001:db8::5", "fd7a:115c:a1e0::f101:1d88", "100.71.29.14", "169.254.220.69"}
	if !slices.Equal(ips, want) {
		t.Fatalf("got %v, want %v", ips, want)
	}
}
