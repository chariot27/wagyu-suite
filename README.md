# Wagyu Suite 🥩

**Open-source web security testing toolkit - The Java Spring alternative to Burp Suite**

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL%20v3-blue.svg)](https://www.gnu.org/licenses/agpl-3.0)
[![Java 21](https://img.shields.io/badge/Java-21-blue.svg)](https://adoptium.net/)
[![Maven](https://img.shields.io/badge/Maven-3.9-green.svg)](https://maven.apache.org/)

## Features

### Phase 1 (Current)
- **Intercepting Proxy** - Capture and manipulate HTTP/HTTPS traffic
- **Repeater** - Manual request replay and modification
- **Decoder** - Encode/decode data (Base64, URL, Hex, etc.)
- **Comparer** - Compare responses side by side

### Phase 2 (Planned)
- **Intruder** - Automated attacks WITHOUT rate limiting (Sniper, Battering Ram, Pitchfork, Cluster Bomb)
- **Session Handling** - Session rules and macros
- **Project Files** - Save/load project sessions

### Phase 3 (Future)
- **Active Scanner** - Automated vulnerability scanning
- **Web Crawler** - Discover application structure
- **Collaborator** - Out-of-band testing (OOB)

## Architecture

```
wagyu-suite/
├── wagyu-core/          # Core models and utilities
├── wagyu-proxy/         # Intercepting HTTP/HTTPS proxy
├── wagyu-repeater/      # Manual request replay
├── wagyu-intruder/      # Automated attack engine
├── wagyu-scanner/       # Vulnerability scanner
├── wagyu-collaborator/  # OOB testing server
├── wagyu-ui/            # JavaFX desktop UI
└── wagyu-api/           # REST API
```

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Java 21 |
| Backend | Spring Boot 3.x |
| UI | JavaFX |
| Proxy | Netty |
| Database | SQLite |
| TLS | Bouncy Castle |
| Build | Maven |
| Async | Spring Async + CompletableFuture |

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.9+

### Build

```bash
git clone https://github.com/your-username/wagyu-suite.git
cd wagyu-suite
mvn clean install
```

### Run

```bash
# Run the UI
java -jar wagyu-ui/target/wagyu-ui-1.0.0-SNAPSHOT.jar

# Run the API
java -jar wagyu-api/target/wagyu-api-1.0.0-SNAPSHOT.jar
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

The project uses async processing for:
- **Proxy**: Parallel request handling
- **Intruder**: Concurrent attack execution
- **Scanner**: Parallel vulnerability checks
- **Crawler**: Concurrent page fetching

## Comparison with Burp Suite

| Feature | Wagyu Suite | Burp Community | Burp Pro |
|---------|-------------|----------------|----------|
| Intercepting Proxy | ✅ | ✅ | ✅ |
| Repeater | ✅ | ✅ | ✅ |
| Intruder | ✅ No limits | ⚠️ Throttled | ✅ |
| Active Scanner | 🔜 | ❌ | ✅ |
| Collaborator | 🔜 | ❌ | ✅ |
| Project Files | 🔜 | ❌ | ✅ |
| Open Source | ✅ | ❌ | ❌ |
| Free | ✅ | ✅ | ❌ ($449/yr) |

## Contributing

Contributions are welcome! Please read our [Contributing Guidelines](CONTRIBUTING.md) first.

## License

This project is licensed under the GNU Affero General Public License v3.0 - see the [LICENSE](LICENSE) file for details.

## Disclaimer

This tool is for authorized security testing only. Always obtain proper authorization before testing any system you don't own.
