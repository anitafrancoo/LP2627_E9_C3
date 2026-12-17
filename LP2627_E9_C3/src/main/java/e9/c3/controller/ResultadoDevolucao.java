package e9.c3.controller;

import e9.c3.dto.DevolucaoDTO;
import javafx.scene.control.Alert;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

//mostra o resultado de uma devolução (criada ou validada) numa janela de informação
public class ResultadoDevolucao {

    public static void mostrar(DevolucaoDTO d) {
        StringBuilder texto = new StringBuilder();
        texto.append("Estado: ").append(d.estado()).append("\n");
        texto.append("Dias de atraso: ").append(d.diasAtraso()).append("\n");
        texto.append("Danificado: ").append(d.danificado() ? "Sim" : "Não").append("\n");

        if (d.multas() == null || d.multas().isEmpty()) {
            texto.append("Multas: nenhuma\n");
        } else {
            texto.append("Multas:\n");
            for (DevolucaoDTO.MultaItem m : d.multas()) {
                texto.append("  - ").append(m.tipo()).append(": ")
                     .append(String.format("%.2f €", m.valor())).append("\n");
            }
        }

        if ("NOTOK".equals(d.estado())) {
            texto.append("\nSem comprovativo: as multas só são aplicadas depois de a devolução ser validada.\n");
        }

        //copia o ID para a área de transferência, para o colar no formulário de validação
        ClipboardContent conteudo = new ClipboardContent();
        conteudo.putString(d.id().toString());
        Clipboard.getSystemClipboard().setContent(conteudo);
        texto.append("\nID da devolução (copiado): ").append(d.id());

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText("Resultado da devolução");
        alert.setContentText(texto.toString());
        alert.showAndWait();
    }
}