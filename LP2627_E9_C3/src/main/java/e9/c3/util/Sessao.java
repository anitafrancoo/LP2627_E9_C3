
package e9.c3.util;

import java.util.UUID;

import e9.c3.dto.UtilizadorDTO;

public class Sessao {

    private static UtilizadorDTO utilizador;

    public static void iniciar(UtilizadorDTO u) {
        utilizador = u;
    }

    public static void terminar() {
        utilizador = null;
    }

    public static boolean estaAutenticado() {
        return utilizador != null;
    }

    public static UtilizadorDTO getUtilizador() {
        return utilizador;
    }

    public static UUID id() {
        if (utilizador == null) {
            return null;
        }

        return utilizador.id();
    }

    public static boolean isAdmin() {
        return utilizador != null
                && "ADMIN".equals(utilizador.role());
    }

    public static boolean isCliente() {
        return utilizador != null
                && "CLIENTE".equals(utilizador.role());
    }
}
