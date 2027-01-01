# Maintaining the Croc patches

[`CROC_VERSION`](CROC_VERSION) records the upstream tag for the current engine in [`croc-src/`](croc-src/). Keep this guide beside the source tree so the updater can replace the tree without including the guide in its upstream patch. The app also ships a separate, frozen [legacy engine](CROC_VERSION_LEGACY).

## Patch inventory

| Area | Behavior to keep | Where to look |
| --- | --- | --- |
| Android DNS | Try the active network's `CROC_DNS` servers before public resolvers for direct relay addresses and TXT lookups. Keep DNS through the proxy when one is configured. Allow HTTP DNS fallback on Android, including the Linux ARMv7 build, and when internal DNS is enabled. | [`android_dns.go`](croc-src/src/models/android_dns.go), [`constants.go`](croc-src/src/models/constants.go), [`txt.go`](croc-src/src/models/txt.go) |
| Debug startup | Give the optional debug public-IP lookup a one-second deadline so a DNS outage cannot delay the transfer long enough for the other peer to time out. | [`cli.go`](croc-src/src/cli/cli.go) |
| Relay selection | Give the first receiver relay candidate six seconds for the connection and authenticated sender probe. Give later candidates three seconds each. Require the authenticated probe before selecting a candidate. | [`relay_dial.go`](croc-src/src/croc/relay_dial.go) |
| Local discovery and legacy peers | Give the local probe 2.5 seconds. Continue on an already selected relay if discovery expires or the peer replies `no-local`. Keep classifying a versionless v10 probe reply as a protocol-version mismatch so the app can offer the legacy engine. | [`croc.go`](croc-src/src/croc/croc.go), [`receiver_probe.go`](croc-src/src/croc/receiver_probe.go), [`local_probe_test.go`](croc-src/src/croc/local_probe_test.go) |
| Tailcat startup | Fall back to a static network monitor if live monitoring fails. Activate the selected DERP relay early and retry the initial handshake every 250 ms within its deadline. Preserve each waiting dial's own deadline and allow a retry after failed startup. Convert a panic during background preparation into a setup error. | [`tailcat.go`](croc-src/internal/tailcat/tailcat.go), [`tailcat_negotiation.go`](croc-src/src/croc/tailcat_negotiation.go) |
| F-Droid packaging | Regenerate the Go vendor tree, then run the app's asset preparation script. It stores selected Tailscale web assets as plain JavaScript and adjusts the debugger's embed pattern and handlers. | [`prepare-croc-vendor.py`](../tools/prepare-croc-vendor.py) |

## Weekly updater

[Check for croc updates](../.github/workflows/croc-update.yml) runs on Sundays at 05:00 UTC. You can also run it from **Actions → Check for croc updates → Run workflow**. Put this workflow and the patches you want to carry forward on the default branch before running it there. [GitHub's manual workflow instructions](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)

When it finds a different upstream release, the workflow compares the checked-in `croc-src` source against `CROC_VERSION`, excluding `vendor/`, and reapplies the resulting patch to the new tag with `git apply --3way`. A conflict stops the update. The workflow regenerates `vendor/`, applies the F-Droid asset changes, builds the host and both Android targets, and runs focused tests plus a loopback file transfer before opening a PR. Later runs preserve an open update PR and its manual fixes. If the tracked tag is already the latest release, the workflow reports that it is up to date.

For a patch conflict, check the **Update croc source and preserve app changes** step. Resolve the affected behavior against the inventory above. If upstream already covers a patch, keep the corresponding regression test or document the upstream equivalent in the update PR.

## Before merging an update

- Review the replayed patch against the inventory, especially relay selection, the Android DNS path, and Tailcat startup. Review any F-Droid scan or stale version warnings in the PR.
- Confirm the focused tests passed. The updater checks that both deadline regression tests are present before running them. The suite covers the debug lookup deadline, DNS and proxy handling, delayed and declined local probes, the v10 probe response, authenticated relay selection, and the Tailcat deadline and retry under the race detector. The loopback smoke test uses the updated engine on both ends.
- Test mixed versions with a stock build of the new upstream tag and the patched build on a local relay. Try both sender/receiver directions with default discovery and with an explicit receiver address (`--ip`). Compare the received file byte for byte. Repeat the patched-sender case with `--debug` in an environment where the system lookup for the public-IP endpoint fails and the `CROC_DNS` server is unresponsive. This catches the startup delay that previously caused the stock receiver to time out.
- On Android, send and receive using a relay hostname on Wi-Fi and mobile data to exercise DNS. Verify that the app still offers the legacy engine when a v10 peer is detected. Check the `arm64-v8a` and `armeabi-v7a` builds on their supported devices when available.
