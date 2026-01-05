package com.plat.app.handlers;

import com.plat.app.constants.RtmpConstants;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class ServerIO {
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Socket socket;

    public ServerIO(final Socket socket) throws IOException {
        this.socket = socket;
        socket.setTcpNoDelay(true);
        this.in = new DataInputStream(socket.getInputStream());
        this.out = new DataOutputStream(socket.getOutputStream());
    }

    public byte readVersion() throws IOException {
        return in.readByte();
    }

    public byte readByte() throws IOException {
        return in.readByte();
    }

    public byte[] readBytes() throws IOException {
        byte[] buf = new byte[128];
        in.readFully(buf);
        return buf;
    }

    public byte[] readBytes(byte[] buf) throws IOException {
        in.readFully(buf);
        return buf;
    }

    public byte[] readHandshake() throws IOException {
        byte[] buf = new byte[RtmpConstants.HANDSHAKE_PACKET_SIZE];
        in.readFully(buf);
        return buf;
    }

    public void writeVersion() throws IOException {
        out.writeByte(RtmpConstants.RTMP_VERSION);
    }

    public void closeSocket() throws IOException {
        socket.close();
    }

    public void writeByte(byte data) throws IOException {
        out.write(data);
    }

    public void writeBytes(byte[] data) throws IOException {
        out.write(data);
    }

    public void flush() throws IOException {
        out.flush();
    }
}
