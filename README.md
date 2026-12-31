# RTMP Ingest Server

A Java implementation of an RTMP server built to explore streaming protocols and media container formats. It accepts a single publishing client over blocking TCP and records incoming media as FLV files.

## Scope

- RTMP handshake
- AMF0 encoding and decoding
- Chunk parsing, header compression and message reassembly
- Media stream lifecycle management
- Audio, video and metadata ingestion
- FLV container generation

**Note**: This version implements a small subset of the RTMP control messages.

## Architecture

```text
RTMP client → RtmpServer → StreamHandler → Dispatcher → FlvWriter
```

`HandshakeHandler` establishes the RTMP session before message processing begins. `StreamHandler` reconstructs messages from chunks, `Dispatcher` routes messages by type, and `FlvWriter` serializes media into an FLV container.

## Usage

Start `RtmpServer`, listening on TCP port `1935`.

Publish audio:

```bash
ffmpeg -i sample.mp3 -f flv rtmp://127.0.0.1:1935/live/stream
```

Publish video:

```bash
ffmpeg -i sample.mp4 -f flv rtmp://127.0.0.1:1935/live/stream
```

The server records media to `<streamKey>.flv` in its working directory.

## References

- [Adobe RTMP Specification (2012)](https://heesu0.github.io/rfc/rtmp/rtmp)
- [FLV File Format Specification 10.1](https://ossrs.io/lts/en-us/assets/files/flv_v10_1-5244d3059e5425eb03a15eb24537bd59.pdf)
- [AMF0 Specification](https://ossrs.io/lts/en-us/assets/files/amf0_spec_121207-ac97fd4db9408706cd816b681ca3918c.pdf)
