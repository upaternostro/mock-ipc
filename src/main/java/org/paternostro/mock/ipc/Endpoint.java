package org.paternostro.mock.ipc;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;

/**
 * Wraps an IPC connection (i.e. a socket or something like that).
 * <p>
 * An {@code Endpoint} abstracts a bidirectional communication channel so that
 * client/server code can be written once and exercised both against a real
 * {@link java.net.Socket} (via {@link AbstractSocketEndpointImpl} and derived classes {@link ClientSocketEndpointImpl} and {@link ServerSocketEndpointImpl}) and against an
 * in-memory pipe (via {@link PipeEndpointImpl}) during unit tests.
 * <p>
 * Instances are normally obtained through {@link EndpointFactory} rather than
 * constructed directly.
 * <p>
 * Copyright Ugo Paternostro 2026. Licensed under the EUPL-1.2 or later.
 *
 * @since 0.1
 * @see EndpointFactory
 * @see AbstractSocketEndpointImpl
 * @see ClientSocketEndpointImpl
 * @see ServerSocketEndpointImpl
 * @see PipeEndpointImpl
 */
public interface Endpoint extends Closeable {
    /**
     * Constant used to disable timeouts
     *
     * @since 0.4
     */
    public static final int INFINITE_TIMEOUT = 0;

    /**
     * Tells whether this endpoint is currently connected.
     * <p>
     * This means "usable now": once the endpoint has been closed it is not
     * connected any more, even if the underlying transport (for instance
     * {@link java.net.Socket#isConnected()}) keeps reporting that it has been
     * connected at some point.
     *
     * @return {@code true} if the endpoint is connected and its streams can
     *         be used, {@code false} otherwise
     */
    boolean isConnected();

    /**
     * Establishes the underlying connection, if it is not already
     * established.
     * <p>
     * Endpoints that are connected by construction (such as
     * {@link PipeEndpointImpl}) may implement this as a no-op.
     *
     * @throws IOException if the connection cannot be established
     */
    void connect() throws IOException;

    /**
     * Returns the stream used to write data to the other end of the
     * connection.
     *
     * @return the output stream for this endpoint
     * @throws IOException if the stream cannot be obtained
     */
    OutputStream getOutputStream() throws IOException;

    /**
     * Returns the stream used to read data coming from the other end of the
     * connection.
     *
     * @return the input stream for this endpoint
     * @throws IOException if the stream cannot be obtained
     */
    InputStream getInputStream() throws IOException;

    /**
     * Closes the endpoint and releases any resource associated with it.
     * <p>
     * As required by {@link Closeable#close()}, closing an endpoint that is
     * already closed, or that has never been connected, has no effect. After
     * this call {@link #isConnected()} returns {@code false} and the streams
     * can no longer be obtained.
     *
     * @throws IOException if an I/O error occurs while closing the endpoint
     */
    @Override
    void close() throws IOException;

    /**
     * Enable/disable connect timeout
     * with the specified timeout, in milliseconds. With this option set
     * to a non-zero timeout, a connect() call on the Endpoint will block
     * for only this amount of time.  If the timeout
     * expires, a <B>java.net.SocketTimeoutException</B> is raised. The
     * timeout must be {@code > 0}.
     * A timeout of zero is interpreted as an infinite timeout.
     * Has no effect on Pipe based endpoints.
     *
     * @param millis the specified timeout, in milliseconds.
     * @since 0.4
     * @see #getConnectTimeout()
     */
    default void setConnectTimeout(int millis)
    {
        if (millis < 0) throw new IllegalArgumentException("setConnectTimeout: timeout can't be negative");

        // ignored here: pipes have no timeouts/keep alive, redefined in AbstractSocketEndpointImpl
    }

    /**
     * Returns setting for connect timeout.
     * 0 returns implies that the option is disabled (i.e., timeout of infinity).
     *
     * @return the setting for connect timeout
     * @since 0.4
     * @see #setConnectTimeout(int)
     */
    default int getConnectTimeout()
    {
        return INFINITE_TIMEOUT;
    }

    /**
     * Enable/disable read timeout
     * with the specified timeout, in milliseconds. With this option set
     * to a non-zero timeout, a read() call on the InputStream associated with
     * this Endpoint will block for only this amount of time.  If the timeout
     * expires, a <B>java.net.SocketTimeoutException</B> is raised, though the
     * Endpoint is still valid, but take care to verify protocol status.
     * The option <B>must</B> be enabled
     * prior to entering the blocking operation to have effect. The
     * timeout must be {@code > 0}.
     * A timeout of zero is interpreted as an infinite timeout.
     * Has no effect on Pipe based endpoints.
     *
     * @param millis the specified timeout, in milliseconds.
     * @exception SocketException if there is an error
     * in the underlying protocol, such as a TCP error.
     * @since 0.4
     * @see Socket#setSoTimeout(int)
     * @see #getReadTimeout()
     */
    default void setReadTimeout(int millis) throws SocketException
    {
        if (millis < 0) throw new IllegalArgumentException("setReadTimeout: timeout can't be negative");

        // ignored here: pipes have no timeouts/keep alive, redefined in AbstractSocketEndpointImpl
    }

    /**
     * Returns setting for read timeout.
     * 0 returns implies that the option is disabled (i.e., timeout of infinity).
     *
     * @return the setting for read timeout
     * @exception SocketException if there is an error
     * in the underlying protocol, such as a TCP error.
     * @since 0.4
     * @see Socket#getSoTimeout()
     * @see #setReadTimeout(int)
     */
    default int getReadTimeout() throws SocketException
    {
        return INFINITE_TIMEOUT;
    }

    /**
     * Enable/disable keep alive.
     * Has no effect on Pipe based endpoints.
     *
     * @param on  whether or not to have socket keep alive turned on.
     * @exception SocketException if there is an error
     * in the underlying protocol, such as a TCP error.
     * @since 0.4
     * @see Socket#setKeepAlive(boolean)
     * @see #getKeepAlive()
     */
    default void setKeepAlive(boolean on) throws SocketException
    {
        // ignored here: pipes have no timeouts/keep alive, redefined in AbstractSocketEndpointImpl
    }

    /**
     * Tests if keep alive is enabled.
     *
     * @return a {@code boolean} indicating whether or not
     *         keep alive is enabled.
     * @exception SocketException if there is an error
     * in the underlying protocol, such as a TCP error.
     * @since 0.4
     * @see Socket#getKeepAlive()
     * @see #setKeepAlive(boolean)
     */
    default boolean getKeepAlive() throws SocketException
    {
        return false;
    }
}