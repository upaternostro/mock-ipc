package org.paternostro.mock.ipc;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * {@link Endpoint} implementation backed by a real {@link Socket} for use in clients.
 * <p>
 * Copyright Ugo Paternostro 2026. Licensed under the EUPL-1.2 or later.
 *
 * @since 0.2
 */
public class ClientSocketEndpointImpl extends AbstractSocketEndpointImpl {
    private InetAddress inetAddr;
    private int         port;

    ClientSocketEndpointImpl() {
        super();

        this.inetAddr   = null;
        this.port       = 0;
    }
    
    /**
     * Configures this endpoint to connect to the given address and port when
     * {@link #connect()} is called.
     * <p>
     * Typically used for the client side of a connection.
     *
     * @param inetAddr the address to connect to
     * @param port the port to connect to
     */
    void init(InetAddress inetAddr, int port) {
        init(inetAddr, port, INFINITE_TIMEOUT);
    }

    /**
     * Configures this endpoint to connect to the given address and port with
     * a given connection timeout when {@link #connect()} is called.
     * <p>
     * Typically used for the client side of a connection.
     *
     * @param inetAddr the address to connect to
     * @param port the port to connect to
     * @param connectTimeout the connection timeout, in milliseconds
     * @since 0.4
     */
    void init(InetAddress inetAddr, int port, int connectTimeout) {
        this.inetAddr   = inetAddr;
        this.port       = port;
        setConnectTimeout(connectTimeout);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Opens a new {@link Socket} to the address and port configured via
     * {@link #init(InetAddress, int)}.
     */
    @Override
    public void connect() throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(inetAddr, port), connectTimeout);
        socket.setSoTimeout(readTimeout);
        socket.setKeepAlive(keepAlive);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The socket is created by {@link #connect()}, so before that the
     * endpoint is not connected.
     *
     * @since 0.4
     */
    @Override
    public OutputStream getOutputStream() throws IOException {
        if (socket == null) throw new IOException("Endpoint is not connected");

        return super.getOutputStream();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The socket is created by {@link #connect()}, so before that the
     * endpoint is not connected.
     *
     * @since 0.4
     */
    @Override
    public InputStream getInputStream() throws IOException {
        if (socket == null) throw new IOException("Endpoint is not connected");

        return super.getInputStream();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The socket is created by {@link #connect()}, so before that the
     * endpoint is not connected.
     *
     * @since 0.3
     */
    @Override
    public boolean isConnected() {
        return socket != null && super.isConnected();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The socket is created by {@link #connect()}, so closing an endpoint
     * that has never been connected has nothing to close.
     *
     * @since 0.3
     */
    @Override
    public void close() throws IOException {
        if (socket != null) super.close();
    }
}
