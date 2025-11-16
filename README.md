### RTMP Server

---

**Exploratory project on Real Time Messaging Protocol**

### Feature Roadmap

- TCP I/O
- RTMP Handshake
- Chunk Parsing 
- AMF0 Encode/Decode
- NetConnection/NetStream handshake (current)
- NIO

### Additional Notes

- This project is in progress and under active development.

- RTMP’s NetConnection/NetStream handshake is notoriously chatty—connect → _result → onBWDone → releaseStream → FCPublish → createStream → _result → publish → onStatus before a single
media packet flows.
