# Collaborative Whiteboard — Java RMI

A university distributed systems project.

A real-time multi-user whiteboard: one manager hosts a session, other users
join remotely, and everyone sees drawing actions and chat messages appear
live. Built entirely on Java RMI (no external libraries) — the interesting
part is designing the remote interfaces and keeping shared state consistent
across clients who can join, get kicked, or drop out at any time.

## Architecture

**Server side**
- **`IRemoteWhiteBoard`** — the RMI interface exposed by the server: join
  requests, client (de)registration, kicking users, fetching/loading board
  state, broadcasting draw commands and chat.
- **`RemoteWhiteBoard`** — server implementation. Holds the connected client
  registry (`ConcurrentHashMap`) and the full draw command history
  (`CopyOnWriteArrayList`) so late joiners can be replayed the whole board.
  Join requests pop a confirm dialog on the manager's GUI — the session
  owner approves or rejects each new user by name.

**Client side (callback)**
- **`IClientService`** — the RMI callback interface. This is what makes it
  "live": the server holds a reference to each client's own RMI object and
  pushes updates to it directly, rather than clients polling.
- **`ClientService`** — implementation that receives board updates, user
  list changes, chat messages, and disconnect notifications and applies them
  to the local GUI.

**Shared**
- **`DrawCommand`** — serializable value object for a single drawing action
  (shape type, coordinates, color, stroke size, or text). This is what
  travels over RMI in both directions and what gets replayed to rebuild
  board state for a new client.
- **`WhiteBoardFrame` / `WhiteBoardPanel`** — Swing UI: canvas, tool
  selection, user list, chat panel.

**Entry points**
- **`CreateWhiteBoard`** — manager side. Starts the RMI registry, creates the
  `RemoteWhiteBoard`, opens the manager GUI.
  Usage: `java CreateWhiteBoard <server_ip> <rmi_port> <manager_username>`
- **`JoinWhiteBoard`** — client side. Looks up the remote whiteboard and
  requests to join under a chosen username.

## Run

```bash
javac -d out src/*.java
java -cp out CreateWhiteBoard localhost 1099 alice   # manager
java -cp out JoinWhiteBoard localhost 1099 bob       # in a second terminal
```

The manager approves each join request. The RMI registry is started by `CreateWhiteBoard`.
