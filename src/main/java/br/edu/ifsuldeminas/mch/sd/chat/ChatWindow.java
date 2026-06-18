package br.edu.ifsuldeminas.mch.sd.chat;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Interface grafica (Swing) do chat.
 *
 * <p>Exibe o historico de mensagens em um {@link JTextArea} e permite o envio
 * por um {@link JTextField} (com botao "Enviar" ou tecla Enter).</p>
 *
 * <p>Implementa {@link MessageListener}: as mensagens vindas da rede chegam
 * pela Thread de recepcao e sao exibidas na tela. Como toda alteracao de
 * componentes Swing deve ocorrer na <em>Event Dispatch Thread</em> (EDT), o
 * texto e adicionado via {@link SwingUtilities#invokeLater}.</p>
 */
public class ChatWindow extends JFrame implements MessageListener {

    private final JTextArea messageArea;
    private final JTextField inputField;
    private final MulticastChat chat;

    public ChatWindow(MulticastChat chat) {
        super("Chat Multicast - " + chat.getNickname());
        this.chat = chat;

        messageArea = new JTextArea();
        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(messageArea);

        inputField = new JTextField();
        JButton sendButton = new JButton("Enviar");

        JPanel bottom = new JPanel(new BorderLayout(5, 0));
        bottom.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);

        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        // Enviar pelo botao ou pela tecla Enter no campo de texto.
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        // Ao fechar a janela: sai do grupo, libera o socket e encerra o app.
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                chat.close();
                dispose();
                System.exit(0);
            }
        });

        setSize(480, 380);
        setLocationRelativeTo(null);
    }

    /** Le o campo de texto e pede para a camada de rede enviar a mensagem. */
    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            chat.send(text);
            inputField.setText("");
            inputField.requestFocusInWindow();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Erro ao enviar: " + ex.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Recebe a mensagem da rede (chamado pela Thread de recepcao) e a exibe
     * na tela com seguranca, agendando a atualizacao na EDT.
     */
    @Override
    public void onMessageReceived(String message) {
        SwingUtilities.invokeLater(() -> {
            messageArea.append(message + "\n");
            messageArea.setCaretPosition(
                    messageArea.getDocument().getLength());
        });
    }

    /** Exibe um aviso local (nao enviado a rede), apenas informativo. */
    public void showSystemMessage(String message) {
        onMessageReceived("-- " + message + " --");
    }
}
