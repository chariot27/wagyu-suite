# Wagyu Suite 🥩

**Open-source web security testing toolkit - The Java Spring alternative to Burp Suite**

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL%20v3-blue.svg)](https://www.gnu.org/licenses/agpl-3.0)
[![Java 25](https://img.shields.io/badge/Java-25-blue.svg)](https://adoptium.net/)
[![Maven](https://img.shields.io/badge/Maven-3.9-green.svg)](https://maven.apache.org/)

## Features

### Phase 1 (Completed)
- **Intercepting Proxy** - Capture and manipulate HTTP/HTTPS traffic
- **Repeater** - Manual request replay and modification (Wait for real response)
- **Intruder** - Automated attacks WITHOUT rate limiting (Sniper, Battering Ram, Pitchfork, Cluster Bomb)
- **Dynamic Themes** - Seamless toggle between Light mode and Dracula at Night.

### Phase 2 (Completed)
- **Scope** - Scope management with in-scope/out-of-scope classification, subfinder integration, and export
- **Port Scans** - Visual nmap command builder with 9 option categories and real-time terminal
- **Reverse Engineering** - WebView-based client-side analysis with JS beautifier and request inspector

### Phase 3 (Planned)
- **Session Handling** - Session rules and macros
- **Project Files** - Save/load project sessions

## Architecture

```
wagyu-suite/
├── wagyu-core/          # Core models, utilities, and MongoDB storage
├── wagyu-proxy/         # Intercepting HTTP/HTTPS proxy
├── wagyu-repeater/      # Manual request replay
├── wagyu-intruder/      # Automated attack engine
└── wagyu-ui/            # JavaFX desktop UI
```

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Java 25 |
| Backend | Spring Boot 3.x |
| UI | JavaFX |
| Proxy | Netty |
| Database | MongoDB (with numeric reference string tables) |
| TLS | Bouncy Castle |
| Build | Maven |
| Async | Spring Async + CompletableFuture |

## Getting Started

### Prerequisites
- Java 25+
- Maven 3.9+
- MongoDB (running on `localhost:27017`)
- Google Chrome/Chromium (for isolated proxy profile)
- **nmap** (for Port Scans tab)
- **subfinder** (for Scope tab, optional)

### Build

```bash
git clone https://github.com/chariot27/wagyu-suite.git
cd wagyu-suite
mvn clean install
```

### Run

We provide a convenient launch script that builds the application and launches it alongside an isolated, proxy-configured Google Chrome instance for immediate testing (bypassing all certificate errors):

```bash
./run-dev.sh
```

## Development

### Run Tests

```bash
# Run all tests
mvn test

# Run specific module tests
mvn test -pl wagyu-core
mvn test -pl wagyu-intruder
```

### Async Processing

The project uses high-performance async processing for:
- **Proxy**: Parallel request handling via Thread Pools (No main-thread blocking)
- **Intruder**: Concurrent payload generation and attack execution
- **Repeater**: Asynchronous socket listening for HTTP responses

## Comparison with Burp Suite

| Feature | Wagyu Suite | Burp Community | Burp Pro |
|---------|-------------|----------------|----------|
| Intercepting Proxy | ✅ | ✅ | ✅ |
| Repeater | ✅ | ✅ | ✅ |
| Intruder | ✅ No limits | ⚠️ Throttled | ✅ |
| Scope Management | ✅ | ✅ | ✅ |
| Port Scanner | ✅ nmap builder | ❌ | ❌ |
| Reverse Engineering | ✅ WebView + JS | ❌ | ✅ |
| Themes (Dracula) | ✅ | ❌ | ❌ |
| Project Files | 🔜 | ❌ | ✅ |
| Open Source | ✅ | ❌ | ❌ |
| Free | ✅ | ✅ | ❌ ($449/yr) |

## Contributing

Contributions are welcome! Please read our [Contributing Guidelines](CONTRIBUTING.md) first.

## License

This project is licensed under the GNU Affero General Public License v3.0 - see the [LICENSE](LICENSE) file for details.

## Disclaimer

This tool is for authorized security testing only. Always obtain proper authorization before testing any system you don't own.

**Ethical Usage Notice:**
- Only test targets that are marked as in-scope in the Scope tab
- Respect the rules and scope of each Bug Bounty program
- The Port Scans and Intruder modules will warn and block out-of-scope targets
- Never use this tool for unauthorized access or malicious purposes
