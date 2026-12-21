package rotas.app;

import javax.swing.SwingUtilities;
import rotas.ui.JanelaPrincipal;

/** Ponto de entrada. */
public class Main {
    public static void main(String[] args) {
        // Atalhos de linha de comando; sem argumentos abre a janela.
        //   --testes      roda os testes das Partes 1 a 5
        //   --prova       prova que a otimização não é aleatória (VRP x 1000 ordens sorteadas)
        //   --validacao   roda a validação experimental (adicione --rapido para a versão curta)
        if (args.length > 0 && args[0].equals("--testes")) {
            rotas.testes.TesteParte1e2.main(args);
            rotas.testes.TesteParte3a5.main(args);
            return;
        }
        if (args.length > 0 && args[0].equals("--prova")) {
            rotas.testes.ProvaNaoAleatorio.main(args);
            return;
        }
        if (args.length > 0 && args[0].equals("--validacao")) {
            rotas.testes.ValidacaoExperimental.main(java.util.Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            SistemaRotas sistema = new SistemaRotas();
            new JanelaPrincipal(sistema).setVisible(true);
        });
    }
}