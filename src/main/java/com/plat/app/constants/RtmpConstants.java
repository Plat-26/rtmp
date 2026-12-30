package com.plat.app.constants;

public class RtmpConstants {

    /** RTMP handshake packet size (C1, S1, S2, C2) */
    public static final int HANDSHAKE_PACKET_SIZE = 1536;

    /** RTMP protocol version byte */
    public static final byte RTMP_VERSION = 0x03;

    /** RTMP control message types */
    public static final byte T_SET_CHUNK_SIZE = 0x01;
    public static final byte T_ABORT_MSG = 0x02;
    public static final byte T_ACK = 0x03;
    public static final byte T_USER_CONTROL = 0x04;
    public static final byte T_WINDOW_ACK_SIZE = 0x05;
    public static final byte T_SET_PEER_BANDWIDTH = 0x06;
    public static final byte T_AUDIO = 0x08;
    public static final byte T_VIDEO = 0x09;
    public static final byte T_COMMAND_AMF0 = 0x14;
    public static final byte T_DATA_MESSAGE = 0x12;
    public static final int T_EOF = 0x0001;
}
