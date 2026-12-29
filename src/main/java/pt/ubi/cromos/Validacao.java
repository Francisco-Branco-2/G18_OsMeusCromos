package pt.ubi.cromos;
import java.time.LocalDate;

/** Validações partilhadas pelas classes do domínio. */
public class Validacao {
    private Validacao() { }

    /** Retira os espaços nas extremidades e identifica o campo na mensagem de erro se o texto ficar vazio. */
    public static String texto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty())
            throw new IllegalArgumentException(campo + " é obrigatório.");
        return valor.trim();
    }
    
    /** Aceita o dia de hoje e datas anteriores para acontecimentos já ocorridos. */
    public static LocalDate dataPassada(LocalDate data, String campo) {
        if (data == null || data.isAfter(LocalDate.now()))
            throw new IllegalArgumentException(campo + " deve ser uma data até hoje.");
        return data;
    }
}
