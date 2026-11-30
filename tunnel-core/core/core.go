// Package core exposes a minimal VPN tunnel for the Osiriss VPN app.
//
// It runs an Xray-core instance (SOCKS inbound on 127.0.0.1:10808, VLESS
// outbound over WebSocket/TLS to the user's own server) and a tun2socks
// engine (gVisor netstack) that forwards packets from the Android TUN
// interface into that SOCKS proxy. The Android VpnService creates the TUN
// device and passes its file descriptor to Start.
//
// This package is built with gomobile bind into an .aar for the app.
package core

import (
	"bytes"
	"fmt"
	"strings"
	"sync"

	"github.com/xtls/xray-core/core"
	"github.com/xtls/xray-core/infra/conf/serial"
	_ "github.com/xtls/xray-core/main/distro/all"
	"github.com/xjasonlyu/tun2socks/v2/engine"
)

var (
	mu           sync.Mutex
	xrayInstance *core.Instance
	running      bool
)

// StartVpn starts the tunnel. tunFd is the file descriptor of the Android
// TUN interface (from ParcelFileDescriptor.detachFd). xrayConfig is the
// Xray JSON config with a SOCKS inbound on 127.0.0.1:10808 and the VLESS
// outbound. Returns "" on success or an error message.
func StartVpn(tunFd int, xrayConfig string) string {
	mu.Lock()
	defer mu.Unlock()

	if running {
		return "already running"
	}
	if tunFd < 0 {
		return "invalid tun fd"
	}
	if strings.TrimSpace(xrayConfig) == "" {
		return "empty xray config"
	}

	cfg, err := serial.LoadJSONConfig(bytes.NewReader([]byte(xrayConfig)))
	if err != nil {
		return fmt.Sprintf("xray config: %v", err)
	}
	inst, err := core.New(cfg)
	if err != nil {
		return fmt.Sprintf("xray init: %v", err)
	}
	if err := inst.Start(); err != nil {
		return fmt.Sprintf("xray start: %v", err)
	}
	xrayInstance = inst

	engine.Insert(&engine.Key{
		MTU:      1500,
		Proxy:    "socks5://127.0.0.1:10808",
		Device:   fmt.Sprintf("fd://%d", tunFd),
		LogLevel: "warning",
	})
	if err := engine.Start(); err != nil {
		inst.Close()
		xrayInstance = nil
		return fmt.Sprintf("tun2socks start: %v", err)
	}

	running = true
	return ""
}

// StopVpn stops the tunnel. Returns "" on success or an error message.
func StopVpn() string {
	mu.Lock()
	defer mu.Unlock()

	if !running {
		return ""
	}
	_ = engine.Stop()
	if xrayInstance != nil {
		_ = xrayInstance.Close()
		xrayInstance = nil
	}
	running = false
	return ""
}

// IsRunning reports whether the tunnel is up.
func IsRunning() bool {
	mu.Lock()
	defer mu.Unlock()
	return running
}

// Version returns the core version string.
func Version() string {
	return "osiriss-core 1.0.0 (xray 26.11.9 + tun2socks)"
}
