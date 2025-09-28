import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    private final Map<Integer, Socket> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        new Main().startServer();
    }

    public void startServer() {
        int clientNum = 1;
        try (ServerSocket serverSocket = new ServerSocket(8887)) {
            System.out.println("Сервер запущено. Очікування підключень...");
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("Підключився клієнт №" + clientNum);

                clients.put(clientNum, client);
                Thread t = new Thread(new ClientHandler(client, this, clientNum));
                t.setDaemon(true);
                t.start();
                clientNum++;
            }
        } catch (IOException e) {
            System.err.println("Помилка сервера: " + e.getMessage());
        }
    }

    public void broadcast(int sender, String message) {
        for (Map.Entry<Integer, Socket> entry : clients.entrySet()) {
            if (entry.getKey() == sender) continue;
            try {
                PrintWriter pw = new PrintWriter(
                        new OutputStreamWriter(entry.getValue().getOutputStream(), "UTF-8"), true);
                pw.println("Клієнт " + sender + ": " + message);
            } catch (IOException e) {
                System.err.println("Втрата з'єднання з клієнтом №" + entry.getKey());
                removeClient(entry.getKey());
            }
        }
    }

    public void removeClient(int num) {
        Socket s = clients.remove(num);
        if (s != null) {
            try { s.close(); } catch (IOException ignored) {}
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final Main server;
        private final int num;

        ClientHandler(Socket socket, Main server, int num) {
            this.socket = socket;
            this.server = server;
            this.num = num;
        }

        @Override
        public void run() {
            try (
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(socket.getInputStream(), "UTF-8"));
                    PrintWriter out = new PrintWriter(
                            new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true)
            ) {
                out.println("Ваш номер: " + num);
                String msg;
                while ((msg = in.readLine()) != null) {
                    if (msg.equalsIgnoreCase("/exit")) break;
                    server.broadcast(num, msg);
                }
            } catch (IOException e) {
                System.err.println("Помилка клієнта №" + num + ": " + e.getMessage());
            } finally {
                server.removeClient(num);
                System.out.println("Клієнт №" + num + " відключився");
            }
        }
    }
}
