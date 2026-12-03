package org.paternostro.mock.ipc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;

import org.junit.Test;

public class EndpointTimeoutTest {
    /** Server sleep delay, i.e. how long the server will wait before writing something */
    public static final int SLEEP   = 1000;
    /** Read timeout, i.e. how long the client will wait, to trigger timeout MUST BE < {@link SLEEP} */
    public static final int TIMEOUT = 200;

    /** The same server logic over any Endpoint: wait, then write one byte. */
    static class SlowServer extends Thread {
        private final Endpoint  endpoint;

        SlowServer(Endpoint endpoint) {
            this.endpoint = endpoint;
            setDaemon(true);
        }

        @Override
        public void run() {
            try (OutputStream os = endpoint.getOutputStream()) {
                Thread.sleep(SLEEP);
                os.write(42);
                os.flush();
            } catch (IOException | InterruptedException e) {
                /* the client may have gone away */
            }
        }
    }

    @Test
    public void socketEndpointTimesOut() throws Exception {
        try (ServerSocket ss = new ServerSocket(0, 0, InetAddress.getLoopbackAddress())) { // bound first: no polling
             Thread acceptor = new Thread(() -> {
                try (Socket s = ss.accept()) {
                    // server side is an Endpoint too
                    new SlowServer(EndpointFactory.getFactory().getSocketEndpoint(s)).run(); // do not spawn another thread
                }
                catch (IOException e) {
                }
             });
            acceptor.setDaemon(true);
            acceptor.start();

            try (Endpoint client = EndpointFactory.getFactory().getSocketEndpoint(ss.getInetAddress(), ss.getLocalPort())) {
                client.setReadTimeout(TIMEOUT); // before connect()
                client.connect();

                try {
                    client.getInputStream().read();
                    fail("timeout expected");
                } catch (SocketTimeoutException expected) {
                }
            }

            acceptor.join();
        }
    }

    @Test
    public void pipeEndpointIgnoresTimeouts() throws Exception {
        Channel     c2s = new Channel(),
                    s2c = new Channel();
        SlowServer  server = new SlowServer(EndpointFactory.getFactory().getPipeEndpoint(s2c, c2s));

        server.start();

        try (Endpoint client = EndpointFactory.getFactory().getPipeEndpoint(c2s, s2c)) {
            client.setReadTimeout(TIMEOUT);
            client.connect();
            assertEquals(42, client.getInputStream().read()); // waits for the byte
        }

        server.join();
    }

    @Test
    public void acceptedSocketEndpointKeepsItsTimeoutsApart() throws Exception {
        try (ServerSocket ss = new ServerSocket(0, 0, InetAddress.getLoopbackAddress());
             Socket client = new Socket(ss.getInetAddress(), ss.getLocalPort());
             Socket accepted = ss.accept()) {
            accepted.setSoTimeout(1234);

            Endpoint server = EndpointFactory.getFactory().getSocketEndpoint(accepted);

            assertEquals(1234, server.getReadTimeout());
            assertEquals(Endpoint.INFINITE_TIMEOUT, server.getConnectTimeout());
        }
    }
}
