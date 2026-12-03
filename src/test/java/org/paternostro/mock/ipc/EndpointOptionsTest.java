package org.paternostro.mock.ipc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;

import org.junit.Test;

/**
 * Tests of the connect timeout, read timeout and keep alive options of the {@link Endpoint}s.
 * <p>
 * The behaviour of the read timeout against a slow server is in {@link TimeoutTest}; the connect timeout
 * is not tested, as there is no reliable way to get a connection attempt to hang on a test machine.
 * 
 * @since 0.4
 * @author Anthrop\c Claude Sonnet 5.5
 */
public class EndpointOptionsTest {
    private static final InetAddress    LOOPBACK = InetAddress.getLoopbackAddress();

    private static Endpoint newClient(int port) {
        return EndpointFactory.getFactory().getSocketEndpoint(LOOPBACK, port);
    }

    /** Nothing is set: no timeouts and no keep alive. */
    @Test(timeout = 5000)
    public void defaults() throws IOException {
        try (Endpoint endpoint = newClient(1)) {
            assertEquals(Endpoint.INFINITE_TIMEOUT, endpoint.getConnectTimeout());
            assertEquals(Endpoint.INFINITE_TIMEOUT, endpoint.getReadTimeout());
            assertFalse(endpoint.getKeepAlive());
        }
    }

    /** The options can be set before connecting: they are kept and then applied to the socket. */
    @Test(timeout = 5000)
    public void setBeforeConnect() throws IOException {
        try (ServerSocket server = new ServerSocket(0, 0, LOOPBACK);
             Endpoint endpoint = newClient(server.getLocalPort())) {
            endpoint.setConnectTimeout(500);
            endpoint.setReadTimeout(300);
            endpoint.setKeepAlive(true);

            // before connecting the values are the ones that have been set...
            assertEquals(500, endpoint.getConnectTimeout());
            assertEquals(300, endpoint.getReadTimeout());
            assertTrue(endpoint.getKeepAlive());

            endpoint.connect();

            // ...and after connecting they are read back from the socket itself
            assertEquals(500, endpoint.getConnectTimeout());
            assertEquals(300, endpoint.getReadTimeout());
            assertTrue(endpoint.getKeepAlive());
        }
    }

    /** The options set on a connected endpoint take effect immediately. */
    @Test(timeout = 5000)
    public void setAfterConnect() throws IOException {
        try (ServerSocket server = new ServerSocket(0, 0, LOOPBACK);
             Endpoint endpoint = newClient(server.getLocalPort())) {
            endpoint.connect();

            try (Socket accepted = server.accept()) {   // the server stays silent
                endpoint.setReadTimeout(200);
                endpoint.setKeepAlive(true);

                assertEquals(200, endpoint.getReadTimeout());
                assertTrue(endpoint.getKeepAlive());

                try {
                    endpoint.getInputStream().read();
                    fail("timeout expected");
                } catch (SocketTimeoutException e) {
                    // expected!
                }
            }
        }
    }

    /** Negative values are refused when they are set, and the previous value is kept. */
    @Test(timeout = 5000)
    public void negativeValuesAreRefused() throws IOException {
        try (Endpoint endpoint = newClient(1)) {
            endpoint.setConnectTimeout(100);
            endpoint.setReadTimeout(200);

            try {
                endpoint.setConnectTimeout(-1);
                fail("IllegalArgumentException expected");
            } catch (IllegalArgumentException e) {
                // expected!
            }

            try {
                endpoint.setReadTimeout(-1);
                fail("IllegalArgumentException expected");
            } catch (IllegalArgumentException e) {
                // expected!
            }

            assertEquals(100, endpoint.getConnectTimeout());
            assertEquals(200, endpoint.getReadTimeout());
        }

        try {
            EndpointFactory.getFactory().getSocketEndpoint(LOOPBACK, 1, -1);
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException e) {
            // expected!
        }
    }

    /** An endpoint that has not been connected has no streams: a clear error, not a NullPointerException. */
    @Test(timeout = 5000)
    public void streamsBeforeConnect() throws IOException {
        try (Endpoint endpoint = newClient(1)) {
            assertFalse(endpoint.isConnected());

            try {
                endpoint.getInputStream();
                fail("IOException expected");
            } catch (IOException e) {
                // expected!
            }

            try {
                endpoint.getOutputStream();
                fail("IOException expected");
            } catch (IOException e) {
                // expected!
            }
        }
    }

    /** A failed connection leaves the endpoint not connected, and it can still be closed. */
    @Test(timeout = 5000)
    public void failedConnect() throws IOException {
        int port;

        try (ServerSocket server = new ServerSocket(0, 0, LOOPBACK)) {
            port = server.getLocalPort();
        } // the port is now closed, nobody is listening

        Endpoint endpoint = newClient(port);

        try {
            endpoint.connect();
            fail("ConnectException expected");
        } catch (ConnectException e) {
            // expected!
        }

        assertFalse(endpoint.isConnected());
        endpoint.close();
    }

    /** Pipes have no timeouts and no keep alive: setting them is harmless and they keep the defaults. */
    @Test(timeout = 5000)
    public void pipesIgnoreTheOptions() throws IOException {
        try (Endpoint endpoint = EndpointFactory.getFactory().getPipeEndpoint(new Channel(), new Channel())) {
            endpoint.setConnectTimeout(100);
            endpoint.setReadTimeout(200);
            endpoint.setKeepAlive(true);

            assertEquals(Endpoint.INFINITE_TIMEOUT, endpoint.getConnectTimeout());
            assertEquals(Endpoint.INFINITE_TIMEOUT, endpoint.getReadTimeout());
            assertFalse(endpoint.getKeepAlive());
        }
    }
}
