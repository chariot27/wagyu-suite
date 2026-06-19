# Wagyu Suite — Manual de Uso

> **Versão:** 1.0.0-SNAPSHOT · **Stack:** Java 25, JavaFX 21, Spring Boot 3.5, Netty 4.1
>
> Ferramenta de proxy HTTP/HTTPS para interceptação e repetição de requisições — voltada para testes de segurança web e engenharia reversa de APIs.

---

## Sumário

1. [O que é o Wagyu Suite](#1-o-que-é-o-wagyu-suite)
2. [Pré-requisitos](#2-pré-requisitos)
3. [Instalação e Execução](#3-instalação-e-execução)
4. [Configurando o Browser como Proxy](#4-configurando-o-browser-como-proxy)
5. [Módulo Proxy — Interceptação (Modo RAW)](#5-módulo-proxy--interceptação-modo-raw)
6. [Módulo Repeater — Requisições Customizadas](#6-módulo-repeater--requisições-customizadas)
7. [Caso de Uso: Testando bancocn.com](#7-caso-de-uso-testando-bancocncom)
8. [Atalhos e Temas](#8-atalhos-e-temas)
9. [Arquitetura Técnica (Novo Motor Assíncrono)](#9-arquitetura-técnica)
10. [Resolução de Problemas](#10-resolução-de-problemas)

---

## 1. O que é o Wagyu Suite

O **Wagyu Suite** é um proxy HTTP local com interface desktop (JavaFX) totalmente modularizada. Ele atua como um *man-in-the-middle* (MITM) entre seu browser e a internet, operando no estilo do Burp Suite:

- **Intercepte** requisições em tempo real de forma assíncrona com fila de pendências.
- **Modifique** a requisição bruta (RAW HTTP) diretamente antes de liberá-la ao servidor.
- **Repita** requisições instantaneamente usando o modo Repeater integrado nativamente.
- **Visualize** o histórico completo de tráfego (Proxy History).

> [!IMPORTANT]
> O Wagyu Suite é uma ferramenta educacional para testes em ambientes **autorizados**. Use apenas em sistemas que você tem permissão de testar.

---

## 2. Pré-requisitos

| Requisito | Mínimo | Testado com |
|-----------|--------|-------------|
| Java      | 21+    | Java 25.0.3 |
| Maven     | 3.9+   | Maven 3.9.x |
| RAM       | 256 MB | —           |
| OS        | Linux / Windows / macOS | Ubuntu 22.04 / Kali Linux |

```bash
java -version
mvn -version
```

---

## 3. Instalação e Execução

### 3.1 Script de Desenvolvimento (Recomendado)

O Wagyu possui um script automático `run-dev.sh` que compila o projeto, lança a UI do Wagyu com o novo "Light Corporate Theme" e já abre uma janela temporária do Firefox configurada com o proxy corretamente.

```bash
cd ~/wagyu-suite
./run-dev.sh
```

### 3.2 Execução Manual

```bash
cd ~/wagyu-suite/wagyu-ui
mvn org.openjfx:javafx-maven-plugin:0.0.8:run
```

---

## 4. Configurando o Browser como Proxy

Por padrão, a nova versão do Wagyu Suite roda na **porta 8081** (para evitar conflitos comuns com aplicações de teste como o DVWA na 8080).

### Firefox

1. **Configurações → Geral → Configurações de Rede → Configurações…**
2. Selecione **Configuração manual de proxy**
3. Preencha: `HTTP Proxy: 127.0.0.1 · Porta: 8081`
4. Marque **Usar este proxy também para HTTPS**

### curl (testes rápidos)

```bash
curl -x http://127.0.0.1:8081 http://bancocn.com/
```

> [!TIP]
> Para acessar sites HTTPS (como o GitHub ou Cloudflare) sem erros de `Software is Preventing Firefox From Safely Connecting`, você precisa confiar no certificado CA do Wagyu.
> **Com o proxy ativo no browser, digite na barra de endereços:** `http://wagyu/`
> O navegador fará o download do certificado. Marque a opção "Trust this CA to identify websites" (Confiar nesta CA para identificar sites) e clique em OK.

---

## 5. Módulo Proxy — Interceptação (Modo RAW)

### 5.1 Iniciando o Proxy

1. O Wagyu inicializará apontando para a porta **8081**.
2. Clique **▶ START** na barra superior verde.
3. Configure seu browser (ou use o Firefox aberto pelo `run-dev.sh`).
4. Navegue — requisições aparecem na tabela **HISTORY**.

### 5.2 Tabela HISTORY

| Coluna | Descrição |
|--------|-----------|
| MTD    | Método HTTP com cor (🟢 GET · 🟡 POST · 🔴 DELETE · 🔵 PUT) |
| STS    | Status HTTP (🟢 2xx · 🟡 3xx · 🔴 4xx · 🔵 5xx) |
| HOST   | Domínio do destino |
| PATH   | Caminho + query string |
| LEN    | Tamanho da resposta |

### 5.3 Fila de Interceptação de Requisições

A intercepção do Wagyu é um **motor assíncrono real**. Ela pausa a conexão TCP do navegador sem travá-lo de forma incorreta e organiza múltiplas requisições simultâneas em uma fila.

**Como Usar:**
1. Marque a caixa superior **☑ INTERCEPT**.
2. Navegue no browser — as páginas vão ficar carregando (loading).
3. Na interface, descerá o **Banner Laranja** avisando do intercept, ex:
   `⚠ INTERCEPTED [5 pendentes] POST bancocn.com /login.php`

**Ações disponíveis:**

| Ação | Efeito |
|------|--------|
| **Modificar RAW** | A área de texto `REQUEST` à direita fica com estilo vermelho e editável. Você pode alterar qualquer cabeçalho ou parâmetro como se fosse um bloco de notas. |
| **▶ Forward** | O Wagyu formata o texto modificado e envia a requisição adulterada ao servidor. Logo em seguida, ele carrega a próxima requisição pendente na fila. |
| **✕ Drop** | Descarta a requisição (servidor nunca a receberá e o client recebe EOF). Carrega a próxima na fila. |

### 5.4 Envio Nativo ao Repeater

Ao clicar em uma linha do **HISTORY** e clicar no botão azul inferior **→ Send to Repeater**:
1. O Request HTTP inteiro será extraído.
2. A UI do Wagyu será comutada **automaticamente** para a aba do Repeater.
3. O Repeater será preenchido com a requisição bruta para você modificá-la e re-enviá-la em 1 clique.

---

## 6. Módulo Repeater — Requisições Customizadas

O Repeater agora utiliza o modo **RAW HTTP Request**, idêntico ao Burp Suite, unificando a área de cabeçalhos e corpo em um único bloco de texto para máxima agilidade.

### 6.1 Como Usar

1. Observe o `RAW REQUEST`. A primeira linha contém a ação: `POST /api/auth HTTP/1.1`.
2. Abaixo dela, você terá os cabeçalhos (`Host: example.com`).
3. Após uma linha em branco obrigatória, começa o corpo (Body).
4. Altere a URL do alvo ou o texto como desejar.
5. Clique no botão azul escuro **▶ SEND**.

A resposta do servidor vai surgir em tempo real no painel **RESPONSE**, já trazendo Status Code (HTTP 200/403/etc) com design colorido e tempo de latência em milissegundos.

### 6.2 Histórico do Repeater (Local)

Na parte inferior do Repeater, existe um **Histórico Independente**. Ele armazena toda tentativa que você dispara no botão SEND, permitindo que você navegue entre execuções antigas clicando na tabela para comparar resultados.

---

## 7. Caso de Uso: Testando bancocn.com

> [!CAUTION]
> Execute somente em ambiente controlado ou com autorização expressa (ex: DVWA na sua máquina virtual).

### Passo 1 — Iniciar proxy

1. Execute `./run-dev.sh`
2. Clique em **▶ START**.
3. O script já abrirá o Firefox direto no `http://bancocn.com/login.php`.

### Passo 2 — Interceptar login e Bypass

1. Ative **☑ INTERCEPT**.
2. Digite senhas ou injeções SQL (`' OR 1=1 --`) no login e aperte Enviar no Firefox.
3. O Wagyu reterá o pacote.
4. Modifique o campo `username=...` no modo RAW do painel de Intercept.
5. Clique **▶ Forward**.
6. Se houver pendentes de imagens e CSS, clique em Forward para tudo, ou desmarque a caixa **INTERCEPT** para deixar o resto fluir automaticamente.

### Passo 3 — Bruteforce no Repeater

1. Vá no History do Proxy, clique na requisição POST de login.
2. Clique no botão gigante azul **→ Send to Repeater**.
3. O Wagyu te levará para o Repeater com a requisição carregada.
4. Mude a senha na área bruta e clique repetidamente em **▶ SEND**, acompanhando as respostas retornadas abaixo.

---

## 8. Atalhos e Temas

A interface utiliza o **Light Corporate Theme** — projetado com cores limpas e tipografia profissional (`Segoe UI / Roboto`) para não cansar a visão e parecer uma ferramenta corporativa oficial. Fontes Mono-espaçadas (`Consolas`) são aplicadas aos editores RAW para evitar erros de formatação.

| Atalho | Ação |
|--------|------|
| `Ctrl+C` / `Ctrl+V` | Copiar e Colar padrão em blocos RAW |
| Selecionar linha | Carga assíncrona automática das respostas nos visualizadores |

---

## 9. Arquitetura Técnica

O Wagyu utiliza um modelo **Observer Event-Bus** descentralizado acoplado ao Spring Boot e Netty.

```mermaid
graph TD
    B[Browser] -->|TCP 8081| H(ProxyHandler / Netty EventLoop)
    H --> M{InterceptManager.decide}
    M -->|INTERCEPT| F(InterceptQueue)
    F -->|Observer Listener| P[ProxyController UI]
    P -.->|Click Forward/Drop| H
    M -->|FORWARD| T(Target Server)
    T -->|Response| H
    H --> B
```

### Principais Otimizações
1. **Fila de Pendências Assíncrona:** A UI lê da fila de pacotes Netty sem travar as threads do Worker Group (`ProxyTransaction`, `interceptRequestAsync`).
2. **Contexto Integrado UI:** O `ProxyController` interage diretamente com o `RepeaterController` via injeção Spring para popular e alternar a aba ativa nativamente.
3. **Parseamento RAW On-the-Fly:** A reconstrução do pacote RAW alterado pelo usuário (com junção de URI e HTTP Headers) no Interceptor foi remodelada para garantir a compatibilidade do tráfego editado.

---

## 10. Resolução de Problemas

### Porta já em uso (Erro: Endereço já em uso)
Se o botão START mostrar esse erro:
```bash
lsof -i :8081
kill -9 PID_DO_PROCESSO
```
Certifique-se de não estar rodando duas instâncias do `WagyuUIApplication`.

### Intercept Queue Travada
O Banner de Interceptação sumiu da tela mas o navegador continua travado (Loading infinito)?
- **Solução:** Na versão `1.0.0-SNAPSHOT` isso está corrigido. Mas caso ocorra, basta desmarcar e marcar o checkbox **☑ INTERCEPT** para que a fila libere todas as pendências não tratadas.

### Requisições Presas ("Loading") sem botão
Significa que uma requisição AJAX travou no fundo e você não notou. Olhe se o cabeçalho amarelo `⚠ INTERCEPTED` possui um contador pendente como `[3 pendentes]`. Clique em `▶▶ Forward All` para esvaziar a fila instantaneamente.

### Erro "Incompatible browser extension or network configuration" no Cloudflare
Páginas com forte proteção WAF e verificação de bots baseada em JavaScript (como Cloudflare Turnstile) bloqueiam o acesso.
**Motivo:** O Wagyu usa a classe `HttpURLConnection` do Java para realizar os repasses HTTP. A assinatura de cliente (fingerprint TLS/JA3, ciphers, ordem de headers) do Java é notoriamente diferente de um navegador real, o que alerta imediatamente sistemas Anti-Bot e WAFs como o Cloudflare. Isso não é um defeito da interceptação do proxy, mas sim uma limitação técnica do cliente HTTP padrão utilizado pela JVM do Java.
**Solução:** Se precisar interagir ativamente com páginas protegidas pelo Cloudflare, precisará configurar regras específicas de bypass, ou o próprio tráfego terá de ser direcionado para domínios secundários e desprotegidos caso disponíveis. A interface de UI ainda registrará a resposta 403 Forbidden lançada pelo Cloudflare perfeitamente em UTF-8!
