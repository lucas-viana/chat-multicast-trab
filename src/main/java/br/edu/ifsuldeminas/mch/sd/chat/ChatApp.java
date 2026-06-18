package br.edu.ifsuldeminas.mch.sd.chat;

import java.io.IOException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada do Chat Multicast.
 *
 * <p>Fluxo de inicializacao:</p>
 * <ol>
 *   <li>solicita o nickname (por argumento de linha de comando ou dialogo);</li>
 *   <li>cria a camada de rede {@link MulticastChat} (entra no grupo);</li>
 *   <li>cria a {@link ChatWindow} e a registra como listener das mensagens;</li>
 *   <li>inicia a Thread de recepcao e exibe a janela.</li>
 * </ol>
 *
 * <p>Uso opcional: {@code java ... ChatApp [nickname] [grupo] [porta]}.
 * Informar o nickname por argumento facilita abrir varias janelas para teste
 * local.</p>
 */
public class ChatApp {

    private static final String DEFAULT_GROUP = "228.6.7.8";
    private static final int DEFAULT_PORT = 3000;

    public static void main(String[] args) {
        final String argNick = args.length > 0 ? args[0] : null;
        final String group = args.length > 1 ? args[1] : DEFAULT_GROUP;
        final int port = args.length > 2
                ? Integer.parseInt(args[2]) : DEFAULT_PORT;

        // Toda a interface grafica e criada na Event Dispatch Thread (EDT).
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // mantem o look and feel padrao
            }

            // 1) Identificador unico (nickname).
            String nickname = argNick;
            if (nickname == null || nickname.trim().isEmpty()) {
                nickname = JOptionPane.showInputDialog(null,
                        "Digite seu nickname:", "Chat Multicast",
                        JOptionPane.QUESTION_MESSAGE);
            }
            if (nickname == null || nickname.trim().isEmpty()) {
                System.exit(0); // usuario cancelou
            }
            nickname = nickname.trim();

            try {
                // 2) Camada de rede: cria o socket e entra no grupo.
                MulticastChat chat = new MulticastChat(group, port, nickname);

                // 3) Interface grafica registrada como ouvinte das mensagens.
                ChatWindow window = new ChatWindow(chat);
                chat.setListener(window);

                // 4) Exibe a janela e inicia a recepcao.
                window.setVisible(true);
                chat.start();
                window.showSystemMessage("Conectado ao grupo " + group + ":"
                        + port + " como [" + nickname + "]");
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Erro ao iniciar o chat: " + e.getMessage(),
                        "Erro", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
