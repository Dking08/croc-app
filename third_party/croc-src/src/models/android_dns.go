package models

import (
	"context"
	"errors"
	"net"
	"net/http"
	"os"
	"strings"
	"time"
)

// Android supplies the active network's resolvers through CROC_DNS because
// pure-Go subprocesses cannot rely on /etc/resolv.conf there.
func resolveHostFallback(ctx context.Context, host string) ([]string, error) {
	return lookupWithFallback(ctx, host, (*net.Resolver).LookupHost)
}

func hasNetworkDNS() bool {
	return strings.TrimSpace(os.Getenv("CROC_DNS")) != ""
}

func lookupWithFallback(ctx context.Context, name string, lookup func(*net.Resolver, context.Context, string) ([]string, error)) ([]string, error) {
	var servers []string
	for server := range strings.SplitSeq(os.Getenv("CROC_DNS"), ",") {
		server = strings.TrimSpace(server)
		if server == "" {
			continue
		}
		if _, _, err := net.SplitHostPort(server); err != nil {
			server = net.JoinHostPort(strings.Trim(server, "[]"), "53")
		}
		servers = append(servers, server)
	}
	servers = append(servers, "1.1.1.1:53", "8.8.8.8:53", "9.9.9.9:53", "1.0.0.1:53", "8.8.4.4:53")

	var lastErr error
	dialer := new(net.Dialer)
	for _, server := range servers {
		if err := ctx.Err(); err != nil {
			return nil, err
		}
		resolver := &net.Resolver{
			PreferGo: true,
			Dial: func(ctx context.Context, network, _ string) (net.Conn, error) {
				return dialer.DialContext(ctx, network, server)
			},
		}
		lookupCtx, cancel := context.WithTimeout(ctx, 3*time.Second)
		addresses, err := lookup(resolver, lookupCtx, name)
		cancel()
		if err == nil {
			return addresses, nil
		}
		var dnsErr *net.DNSError
		if errors.As(err, &dnsErr) && dnsErr.IsNotFound {
			return nil, err
		}
		lastErr = err
	}
	return nil, lastErr
}

func initHTTPDNSFallback() {
	transport, ok := http.DefaultTransport.(*http.Transport)
	if !ok || transport.DialContext == nil {
		return
	}
	dial := transport.DialContext
	transport.DialContext = func(ctx context.Context, network, address string) (net.Conn, error) {
		conn, err := dial(ctx, network, address)
		var dnsErr *net.DNSError
		if !errors.As(err, &dnsErr) {
			return conn, err
		}
		host, port, splitErr := net.SplitHostPort(address)
		if splitErr != nil {
			return nil, err
		}
		addresses, lookupErr := resolveHostFallback(ctx, host)
		if lookupErr != nil {
			return nil, lookupErr
		}
		for _, ip := range addresses {
			conn, err = dial(ctx, network, net.JoinHostPort(ip, port))
			if err == nil {
				return conn, nil
			}
		}
		return nil, err
	}
}
