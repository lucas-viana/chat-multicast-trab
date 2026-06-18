package br.edu.ifsuldeminas.mch.sd.chat;

/**
 * Contrato de notificacao usado pela camada de rede para entregar a uma
 * mensagem recebida do grupo multicast a quem estiver interessado (a GUI).
 *
 * Esse desacoplamento permite que a classe de rede ({@link MulticastChat})
 * nao dependa diretamente da interface grafica ({@link ChatWindow}).
 */
public interface MessageListener {

    /**
     * Invocado pela Thread de recepcao sempre que um datagrama chega.
     *
     * @param message texto ja decodificado, no formato "[nickname] texto"
     */
    void onMessageReceived(String message);
}
