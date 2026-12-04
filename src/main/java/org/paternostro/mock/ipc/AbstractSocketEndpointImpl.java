package org.paternostro.mock.ipc;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;

/**
 * Abstract {@link Endpoint} implementation backed by a real {@link Socket}.
 * <p>
 * This is the implementation meant for production use. It can either wrap an
 * already-connected socket (e.g. one accepted by a {@link java.net.ServerSocket},
 * for the server side) or be configured with a target address and port and
 * open the connection itself when {@link #connect()} is called (for the
 * client side). Instances are normally obtained through
 * {@link EndpointFactory#getSocketEndpoint(InetAddress, int)} or
 * {@link EndpointFactory#getSocketEndpoint(Socket)}.
 * <p>
 * Copyright Ugo Paternostro 2026. Licensed under the EUPL-1.2 or later.
 *
 * @since 0.2
 * @see EndpointFactory#getSocketEndpoint(InetAddress, int)
 * @see EndpointFactory#getSocketEndpoint(Socket)
 */
public abstract class AbstractSocketEndpointImpl implements Endpoint {
    /**
     * The socket this endpoint reads from and writes to: {@code null} on a client endpoint
     * until {@link Endpoint#connect()} creates it.
     */
    protected Socket    socket;

    /**
     * Connect timeout, in milliseconds, used when the socket is connected.
     * {@link Endpoint#INFINITE_TIMEOUT} means no timeout.
     *
     * @since 0.4
     */
    protected int       connectTimeout;

    /**
     * Read timeout, in milliseconds. It is kept until the socket exists, then applied to it.
     * {@link Endpoint#INFINITE_TIMEOUT} means no timeout.
     *
     * @since 0.4
     */
    protected int       readTimeout;

    /**
     * Keep alive setting. It is kept until the socket exists, then applied to it.
     *
     * @since 0.4
     */
    protected boolean   keepAlive;

    /**
     * Creates an uninitialized socket endpoint.
     * <p>
     * The endpoint is unusable until one of the {@code init} methods is
     * called; instances are normally obtained already initialized through
     * {@link EndpointFactory}.
     */
    AbstractSocketEndpointImpl() {
        this.socket         = null;
        this.connectTimeout = INFINITE_TIMEOUT;
        this.readTimeout    = INFINITE_TIMEOUT;
        this.keepAlive      = false;
    }

    /**
     * {@inheritDoc}
     *
     * @return the underlying socket's output stream
     */
    @Override
    public OutputStream getOutputStream() throws IOException {
        return socket.getOutputStream();
    }

    /**
     * {@inheritDoc}
     *
     * @return the underlying socket's input stream
     */
    @Override
    public InputStream getInputStream() throws IOException {
        return socket.getInputStream();
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Unlike {@link Socket#isConnected()}, which stays {@code true} after the
     * socket has been closed, this returns {@code false} once the endpoint
     * has been closed.
     *
     * @return {@code true} if the underlying socket is connected and not
     *         closed
     */
    @Override
    public boolean isConnected() {
        return socket.isConnected() && !socket.isClosed();
    }

    /**
     * {@inheritDoc}
     * <p>
     * Closes the underlying socket.
     */
    @Override
    public void close() throws IOException {
        socket.close();
    }

    @Override
    public void setConnectTimeout(int millis) {
        if (millis < 0) throw new IllegalArgumentException("setConnectTimeout: timeout can't be negative");

        connectTimeout = millis;
    }

    @Override
    public int getConnectTimeout() {
        return connectTimeout;
    }

    @Override
    public void setReadTimeout(int millis) throws SocketException {
        if (millis < 0) throw new IllegalArgumentException("setReadTimeout: timeout can't be negative");

        readTimeout = millis;
        if (isConnected()) socket.setSoTimeout(millis);
    }

    @Override
    public int getReadTimeout() throws SocketException {
        return isConnected() ? socket.getSoTimeout() : readTimeout;
    }

    @Override
    public void setKeepAlive(boolean on) throws SocketException {
        keepAlive = on;
        if (isConnected()) socket.setKeepAlive(on);
    }

    @Override
    public boolean getKeepAlive() throws SocketException {
        return isConnected() ? socket.getKeepAlive() : keepAlive;
    }
}
