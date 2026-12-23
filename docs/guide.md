## Annotated UI Walkthrough

Each numbered red circle highlights the interactive component and its role in the end-to-end flow.
| Annotated Screen | Result State |
|---|---|
| ![NetGuardX annotated](docs/NetGuardX-annotated.png) | Verified on Android 14 emulator |

| Step | Component | Behavior |
|---|---|---|
| **1** | Active Network Card | Identifies current transport (Wi-Fi/Cellular), SSID, and validation state. |
| **2** | Security Score | Computes a 0-100 heuristic risk score across Wi-Fi, Internet, DNS, and VPN. |
| **3** | Live Monitor & Audit | Starts background network monitoring or runs a pre-scan / LAN audit. |
| **4** | Module Navigation | Switches across Dashboard, Pre-Scan, Scanner, Devices, Monitor, and Events. |

