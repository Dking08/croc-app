package croc

import (
	"cmp"
	"net/netip"
	"slices"
)

var (
	tailscaleIPv4 = netip.MustParsePrefix("100.64.0.0/10")
	tailscaleIPv6 = netip.MustParsePrefix("fd7a:115c:a1e0::/48")
)

// preferHomeNetwork is an app patch: it tries the sender's home network
// addresses before VPN ones, which connect on the same Wi-Fi but can be many
// times slower. Nothing is dropped, so remote Tailscale peers still connect.
func preferHomeNetwork(ips []string) {
	slices.SortStableFunc(ips, func(a, b string) int {
		return cmp.Compare(localCandidateRank(a), localCandidateRank(b))
	})
}

func localCandidateRank(ip string) int {
	addr, err := netip.ParseAddr(ip)
	switch {
	case err != nil || addr.IsLinkLocalUnicast():
		return 3
	case tailscaleIPv4.Contains(addr) || tailscaleIPv6.Contains(addr):
		return 2
	case addr.Is4() && addr.IsPrivate():
		return 0
	}
	return 1
}
