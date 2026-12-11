package br.unitins.tp2.mensageria;

import br.unitins.tp2.model.Notificacao;

// Monta o e-mail (assunto e HTML simples) de uma notificacao. Sem dependencia do Quarkus: testavel.
public final class EmailNotificacao {

    private EmailNotificacao() {
    }

    public static String assunto(Notificacao notificacao) {
        return "FinControl: " + notificacao.getTitulo();
    }

    public static String html(Notificacao notificacao, String frontendUrl) {
        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:0 auto;color:#1f1f1f\">");
        html.append("<div style=\"background:#3B1478;color:#fff;padding:16px 24px;font-size:20px;font-weight:bold\">")
                .append("FinControl</div>");
        html.append("<div style=\"padding:24px;border:1px solid #e5e5e5;border-top:0\">");
        html.append("<p>Olá, ").append(escapar(primeiroNome(notificacao.getUsuario().getNome()))).append("!</p>");
        html.append("<h2 style=\"color:#3B1478;font-size:18px\">").append(escapar(notificacao.getTitulo()))
                .append("</h2>");
        html.append("<p>").append(escapar(notificacao.getMensagem())).append("</p>");
        if (notificacao.getLink() != null && frontendUrl != null) {
            html.append("<p><a href=\"").append(escapar(semBarraFinal(frontendUrl) + notificacao.getLink()))
                    .append("\" style=\"display:inline-block;background:#F6C21C;color:#1f1f1f;padding:10px 18px;")
                    .append("text-decoration:none;font-weight:bold;border-radius:4px\">Abrir no FinControl</a></p>");
        }
        html.append("<p style=\"color:#777;font-size:12px;margin-top:24px\">")
                .append("Você recebeu este e-mail porque tem uma conta no FinControl. Não responda: esta caixa ")
                .append("não é monitorada.</p>");
        html.append("</div></div>");
        return html.toString();
    }

    private static String primeiroNome(String nome) {
        if (nome == null || nome.isBlank())
            return "";
        return nome.trim().split("\\s+")[0];
    }

    private static String semBarraFinal(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    static String escapar(String texto) {
        if (texto == null)
            return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
