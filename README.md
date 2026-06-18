# Chat Multicast em Java

Trabalho da disciplina **Sistemas Computacionais Distribuídos** (IFSULDEMINAS –
Campus Machado). Evolui o "Peer de Eco" para um **chat em grupo** usando
**Multicast IP**, com **nickname**, **interface gráfica (Swing)** e **threads**
para a recepção não-bloqueante.

---

## 1. Requisitos do trabalho × implementação

| # | Requisito do roteiro | Onde foi atendido |
|---|----------------------|-------------------|
| 1 | Identificador único (nickname) | `ChatApp` solicita o nickname (diálogo ou argumento) |
| 2 | Mensagem no formato `"[" + nickname + "] " + texto` | `MulticastChat.send()` |
| 3 | Conversão para bytes com `getBytes()` | `MulticastChat.send()` (`getBytes(UTF_8)`) |
| 4 | `InetAddress.getByName()` | construtor de `MulticastChat` |
| 5 | `MulticastSocket` na porta + `joinGroup(group)` | construtor de `MulticastChat` |
| 6 | Ciclo de envio e recebimento na tela | `ChatWindow` (envio) + `onMessageReceived` (exibição) |
| 7 | **Threads** para o `receive()` bloqueante | `MulticastChat` implementa `Runnable`; `start()` cria a Thread receptora |
| 8 | Interface gráfica | `ChatWindow` (Swing) |
| 9 | Comunicação um-para-muitos | qualquer nº de instâncias no grupo `228.6.7.8:3000` |

## 2. Arquitetura

O projeto separa **rede**, **interface** e **inicialização**:

| Classe | Responsabilidade |
|--------|------------------|
| `ChatApp` | Ponto de entrada: pede o nickname, monta e conecta as peças. |
| `MulticastChat` | Camada de rede: socket multicast, `joinGroup`, `send()` e a **Thread** de recepção. |
| `ChatWindow` | Interface gráfica (Swing): exibe o histórico e captura o texto a enviar. |
| `MessageListener` | Contrato que desacopla a rede da GUI (callback `onMessageReceived`). |

```
src/main/java/br/edu/ifsuldeminas/mch/sd/chat/
├── ChatApp.java          (main)
├── MulticastChat.java    (rede + thread receptora)
├── ChatWindow.java       (GUI Swing)
└── MessageListener.java  (callback rede -> GUI)
```

### Diagrama de componentes

```mermaid
flowchart TB
    subgraph App["Processo - uma instancia do chat"]
        direction TB
        APP["ChatApp (main)"]
        WIN["ChatWindow (GUI / EDT)"]
        NET["MulticastChat (rede)"]
        SOCK["MulticastSocket"]
        APP -->|cria| NET
        APP -->|cria| WIN
        WIN -. setListener .-> NET
        NET -->|onMessageReceived| WIN
        NET --> SOCK
    end
    SOCK <-->|"228.6.7.8 : 3000"| GRP(("Grupo Multicast"))
```

## 3. Como funciona (fluxo)

### Envio de uma mensagem

1. O usuário digita o texto e pressiona **Enter** (ou clica **Enviar**).
2. `ChatWindow.sendMessage()` chama `MulticastChat.send(texto)`.
3. `send()` monta `"[nick] texto"`, converte com `getBytes(UTF-8)` e envia um
   `DatagramPacket` para o grupo.
4. O datagrama é entregue a **todos** os membros do grupo — **inclusive ao
   próprio emissor** (loopback do multicast).

```mermaid
flowchart TD
    A([Usuario: Enviar / Enter]) --> B{Texto vazio?}
    B -- Sim --> Z([ignora])
    B -- Nao --> C["monta '[nick] texto'"]
    C --> D["getBytes UTF-8"]
    D --> E["cria DatagramPacket para o grupo"]
    E --> F["socket.send(packet)"]
    F --> G["limpa o campo de texto"]
    G --> Z
```

### Recepção (Thread dedicada)

Como `socket.receive()` **bloqueia** a execução, ele roda em uma **Thread
separada**, criada em `start()`. Assim a interface nunca trava.

```mermaid
flowchart TD
    A([start: cria a Thread receptora]) --> B{running?}
    B -- Nao --> Z([encerra a Thread])
    B -- Sim --> C["socket.receive(packet) - BLOQUEIA"]
    C --> D{socket fechado / erro?}
    D -- Sim --> B
    D -- Nao --> E["decodifica bytes recebidos (getLength, UTF-8)"]
    E --> F["listener.onMessageReceived(msg)"]
    F --> G["GUI atualiza via invokeLater (EDT)"]
    G --> B
```

### Sequência completa (envio → rede → recepção → tela)

```mermaid
sequenceDiagram
    actor U as Usuario
    participant W as ChatWindow (EDT)
    participant C as MulticastChat
    participant S as MulticastSocket
    participant N as Grupo Multicast
    participant R as Thread Receptora

    U->>W: digita texto + Enter
    W->>C: send(texto)
    C->>C: "[nick] texto" -> getBytes(UTF-8)
    C->>S: send(DatagramPacket)
    S->>N: datagrama -> 228.6.7.8:3000
    N-->>R: entrega a todos do grupo (inclui loopback)
    R->>R: receive() desbloqueia
    R->>W: onMessageReceived(msg)  (invokeLater)
    W-->>U: exibe no historico
```

### Topologia um-para-muitos

Um único envio alcança todos os participantes do grupo:

```mermaid
flowchart LR
    A["Alice"] <-->|228.6.7.8:3000| G(("Grupo<br/>Multicast"))
    B["Bob"]   <-->|228.6.7.8:3000| G
    C["Carol"] <-->|228.6.7.8:3000| G
```

### Ciclo de vida da conexão

```mermaid
stateDiagram-v2
    [*] --> Conectado: construtor (joinGroup)
    Conectado --> Recebendo: start() inicia a Thread
    Recebendo --> Recebendo: receive() / onMessageReceived
    Recebendo --> Encerrado: fechar janela -> close() (leaveGroup + socket.close)
    Encerrado --> [*]
```

## 4. Pré-requisitos

- JDK 17 ou superior (testado com JDK 24).
- (Opcional) Apache Maven 3.9+.

## 5. Como compilar e executar

### Opção A — script de teste local (Windows)

Abre 3 janelas na mesma máquina (compila automaticamente se necessário):

```powershell
.\run-local.ps1
```

### Opção B — `javac` / `java`

**Compilar:**

```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java src/main/java).FullName
```

**Executar** (cada janela em um terminal, ou use o script acima):

```powershell
java -cp out br.edu.ifsuldeminas.mch.sd.chat.ChatApp
```

> Você pode passar o nickname como argumento (pula o diálogo):
> `java -cp out br.edu.ifsuldeminas.mch.sd.chat.ChatApp Alice`
> Argumentos opcionais: `ChatApp [nickname] [grupo] [porta]`.

### Opção C — Maven

```powershell
mvn compile
mvn exec:java
```

## 6. Como testar

- **Na mesma máquina:** abra 2–3 janelas (script `run-local.ps1` ou vários
  `java ... ChatApp <nick>`). O que você envia em uma aparece em **todas** —
  é o comportamento um-para-muitos do multicast.
- **Entre computadores na rede:** veja a seção 7.

## 7. Observações importantes

- **Loopback:** você vê as suas próprias mensagens porque o multicast entrega o
  datagrama também ao emissor. A tela reflete exatamente o que trafegou na rede.
- **`joinGroup`/`leaveGroup` deprecados:** usamos `joinGroup(InetAddress)`
  **conforme o roteiro do trabalho**; o método é *deprecated* desde o Java 14
  (a alternativa moderna recebe também um `NetworkInterface`). Compila e
  funciona normalmente; o aviso foi suprimido com `@SuppressWarnings`.
- **Interface de rede (teste entre máquinas):** em PCs com adaptadores virtuais
  (VirtualBox/VMware), o Java pode mandar o multicast pela placa virtual, e os
  pacotes não chegam aos outros computadores. Para o teste entre máquinas,
  **desative temporariamente as placas Host-Only** e deixe ativa apenas a placa
  da rede real (Wi-Fi/Ethernet). Todos os PCs devem estar na **mesma sub-rede**;
  libere o **firewall** para UDP na porta `3000`. Redes Wi-Fi corporativas podem
  bloquear tráfego entre clientes (*AP isolation*).
- **UTF-8:** o envio e a recepção usam UTF-8 e apenas os bytes efetivamente
  recebidos (`getLength()`), preservando acentuação e evitando "lixo" no buffer.
