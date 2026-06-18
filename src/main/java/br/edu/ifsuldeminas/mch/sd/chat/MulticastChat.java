package br.edu.ifsuldeminas.mch.sd.chat;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.charset.StandardCharsets;

/**
 * Camada de comunicacao do chat. Encapsula todo o uso do Multicast IP:
 *
 * <ul>
 *   <li>cria o {@link InetAddress} do grupo (endereco classe D);</li>
 *   <li>cria o {@link MulticastSocket} na porta do grupo e entra no grupo
 *       com {@code joinGroup(group)};</li>
 *   <li>envia mensagens no formato {@code "[nickname] texto"};</li>
 *   <li>recebe mensagens em uma Thread dedicada, pois {@code receive()} e
 *       uma operacao BLOQUEANTE.</li>
 * </ul>
 *
 * A classe implementa {@link Runnable}: o metodo {@link #run()} e o laco de
 * recepcao executado pela Thread iniciada em {@link #start()}.
 */
public class MulticastChat implements Runnable {

    /** Tamanho do buffer de recepcao (em bytes). */
    private static final int BUFFER_SIZE = 1024;

    private final String nickname;
    private final int port;
    private final InetAddress group;
    private final MulticastSocket socket;

    private MessageListener listener;
    private volatile boolean running = false;
    private Thread receiverThread;

    /**
     * Prepara o socket e entra no grupo multicast.
     *
     * @param groupAddress endereco IP do grupo (classe D, ex.: 228.6.7.8)
     * @param port         porta do grupo (ex.: 3000)
     * @param nickname     identificador unico do usuario
     */
    @SuppressWarnings("deprecation") // joinGroup(InetAddress): forma pedida no roteiro do trabalho
    public MulticastChat(String groupAddress, int port, String nickname)
            throws IOException {
        this.nickname = nickname;
        this.port = port;

        // 1) Cria o objeto InetAddress do grupo a partir do endereco textual.
        this.group = InetAddress.getByName(groupAddress);

        // 2) Cria o socket na mesma porta do grupo e ENTRA no grupo.
        //    Sem joinGroup() o socket nao recebe os pacotes do endereco multicast.
        this.socket = new MulticastSocket(port);
        this.socket.joinGroup(group);
    }

    /** Define quem recebe as mensagens (a GUI). Chame antes de {@link #start()}. */
    public void setListener(MessageListener listener) {
        this.listener = listener;
    }

    /** Inicia a Thread responsavel pela recepcao das mensagens. */
    public void start() {
        running = true;
        receiverThread = new Thread(this, "multicast-receiver");
        receiverThread.setDaemon(true);
        receiverThread.start();
    }

    /**
     * Monta a mensagem padronizada, converte para bytes e envia ao grupo.
     * Formato exigido pelo trabalho: {@code "[" + nickname + "] " + texto}.
     */
    public void send(String text) throws IOException {
        String formatted = "[" + nickname + "] " + text;
        byte[] data = formatted.getBytes(StandardCharsets.UTF_8);
        DatagramPacket packet =
                new DatagramPacket(data, data.length, group, port);
        socket.send(packet);
    }

    /**
     * Laco de recepcao (executado na Thread dedicada). Fica bloqueado em
     * {@code receive()} ate chegar um datagrama; ao chegar, decodifica os
     * bytes efetivamente recebidos e notifica o listener.
     */
    @Override
    public void run() {
        byte[] buffer = new byte[BUFFER_SIZE];
        while (running) {
            try {
                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);
                socket.receive(packet); // BLOQUEANTE

                // Usa apenas os bytes realmente recebidos (getLength()),
                // evitando "lixo" do restante do buffer.
                String message = new String(packet.getData(), 0,
                        packet.getLength(), StandardCharsets.UTF_8);

                if (listener != null) {
                    listener.onMessageReceived(message);
                }
            } catch (IOException e) {
                // Quando running == false, o socket foi fechado de proposito
                // (encerramento normal); qualquer outro caso e um erro real.
                if (running) {
                    e.printStackTrace();
                }
            }
        }
    }

    /** Sai do grupo, fecha o socket e encerra a Thread de recepcao. */
    @SuppressWarnings("deprecation") // leaveGroup(InetAddress): par do joinGroup acima
    public void close() {
        running = false;
        try {
            socket.leaveGroup(group);
        } catch (IOException ignored) {
            // socket pode ja estar fechado
        }
        socket.close();
    }

    public String getNickname() {
        return nickname;
    }
}
