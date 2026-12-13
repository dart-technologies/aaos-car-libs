# Host B policy endpoint contract (proposal)

Host B renders a new projection only after the configured daemon admits the exact
drive token and projection bytes. An unavailable endpoint, refused admission or
invalid frame must withdraw guest content; never retry over a different transport
or with a legacy token. A projection tag does not authenticate the daemon to Host B.

| Deployment | Proposed endpoint and peer identity |
| --- | --- |
| Same Linux kernel | Framed stream over a filesystem UDS in a trusted, non-guest-writable directory. The daemon authorizes the connecting guest via `SO_PEERCRED` and an explicit service UID/GID policy. The guest pins the path and its trusted parent/ownership and checks the daemon UID via peer credentials where exposed. Socket ownership alone is not sufficient if the guest can replace the path. |
| Same QNX kernel | Use `/dev/a2ui` or the native channel with a deployment-pinned endpoint. Restrict the endpoint with the platform security policy; verify guests using kernel-supplied client information and authorize expected credentials/types. Require a trusted service identity and name registration for the daemon endpoint. |
| Across guest/host VMs | A configured vsock or platform hypervisor channel is a candidate, not implemented here. The platform must bind both ends to trusted VM/service identities and enforce an allowlist; a caller-supplied CID, port, or socket name is not sufficient authentication. Keep trusted signal ingestion separate from guest requests. |

## Lab bridge only — not a trust boundary

An isolated debug emulator may opt into Android `LocalSocket` in the abstract
namespace at the fixed name `a2ui-policy` with the boolean launch extra
`art.dart.a2ui.carui.extra.LAB_POLICY_SOCKET`. ADB reverse bridges it into
the host daemon's filesystem UDS:

```sh
adb -s "$LAB_SERIAL" reverse localabstract:a2ui-policy "localfilesystem:$DRIVE_SOCKET"
adb -s "$LAB_SERIAL" shell am start -n art.dart.a2ui.carui/.A2uiCarUiActivity \
  --ez art.dart.a2ui.carui.extra.LAB_POLICY_SOCKET true \
  --ez art.dart.a2ui.carui.extra.WINTER_COMMUTE true
```

The daemon sees the bridge's host credentials, not the Android application's
identity. The Android abstract name does not authenticate the host daemon.
Debug builds without the extra retain the existing demo TCP behavior; the extra
is ignored by non-debuggable builds. Never provision this bridge as a production
transport or use it to claim peer authentication.

## Open acceptance items

- Agree on the production cross-VM endpoint and verify identity binding,
  unauthorized-peer denial, and service impersonation refusal on the target.
- When W1 publishes the versioned token, run shared v2, version-mismatch,
  no-downgrade, and exact UTF-8 projection-bound vectors against commit-aligned
  Host B, Linux and QNX artifacts. This lab uses the current bound protocol,
  not W1's versioned daemon.
