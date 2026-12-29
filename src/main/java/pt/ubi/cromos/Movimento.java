package pt.ubi.cromos;
import java.io.Serializable;
import java.time.LocalDate;

/** Registo histórico: não tem setters para não alterar acontecimentos anteriores. */
public class Movimento implements Serializable {
    private static final long serialVersionUID = 1L;
    private int cromoId;
    private String tipo, descricao;
    private LocalDate data;

    /** Associa o acontecimento ao exemplar pelo identificador, que se mantém mesmo quando o nome do cromo muda. */
    public Movimento(int cromoId, String tipo, LocalDate data, String descricao) {
        this.cromoId=cromoId; this.tipo=tipo; this.data=data; this.descricao=descricao;
    }

    public Movimento(Movimento m) { this(m.cromoId,m.tipo,m.data,m.descricao); }

    public int getCromoId() { return cromoId; }

    public String getTipo() { return tipo; }

    public LocalDate getData() { return data; }

    public String getDescricao() { return descricao; }

    @Override public Movimento clone() { return new Movimento(this); }
    
    @Override public String toString() { return data+" | "+tipo+" | Cromo #"+cromoId+" | "+descricao; }
}
