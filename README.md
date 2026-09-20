### RTMP Server

---

**Exploratory project on Real Time Messaging Protocol**

Architecture:

```
Client
  |
  | C0/C1
  v
HandshakeHandler
  |
  | RTMP chunks
  v
BasicHeader / MsgHeader
  |
  v
ChunkStream reassembly
  |
  v
Dispatcher
  +---- protocol control messages
  |
  +---- AMF0 commands
          |
          +-- connect
          +-- createStream

```