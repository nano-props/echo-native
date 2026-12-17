package echo;

import java.io.IOException;

class Main {

    void main() throws IOException {
        var port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        new EchoServer(port).start();
        IO.println("Echo server listening on http://localhost:" + port);
    }
}
