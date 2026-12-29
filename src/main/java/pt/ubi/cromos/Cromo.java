package pt.ubi.cromos;
import java.io.Serializable;
import java.time.LocalDate;

/** Cada objeto representa um exemplar físico, incluindo os repetidos. */
public class Cromo implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String DISPONIVEL = "Disponível";
    public static final String EMPRESTADO = "Emprestado";
    public static final String DESAPARECIDO = "Desaparecido";
    private int id;
    private String nome, colecao, numero, categoria, conservacao, localizacao, origem, notas;
    private double preco;
    private LocalDate dataAquisicao;
    private String estado;
    // Os ficheiros antigos são lidos com fotografia nula.
    private byte[] fotografia;

    public byte[] getFotografia() {
        return fotografia == null ? null : fotografia.clone();
    }

    void setFotografia(byte[] dados) {
        fotografia = dados == null ? null : dados.clone();
    }

    public Cromo() {
        
        this(0, "Sem nome", "Sem coleção", "0", "Geral", "Bom", "Por definir",
             "Por definir", 0, LocalDate.now(), "");
    }
    public Cromo(int id, String nome, String colecao, String numero, String categoria,
                 String conservacao, String localizacao, String origem, double preco,
                 LocalDate dataAquisicao, String notas) {

        if (id < 0) throw new IllegalArgumentException("Identificador inválido.");

        this.id = id;

        setNome(nome); setColecao(colecao); setNumero(numero); setCategoria(categoria);

        setConservacao(conservacao); setLocalizacao(localizacao); setOrigem(origem);

        setPreco(preco); setDataAquisicao(dataAquisicao); setNotas(notas);

        estado = DISPONIVEL;
    }
    /** Cria uma cópia do exemplar com o mesmo identificador e estado. A edição desta cópia deixa o catálogo intacto. */
    public Cromo(Cromo c) {

        this(c.id,c.nome,c.colecao,c.numero,c.categoria,c.conservacao,c.localizacao,
             c.origem,c.preco,c.dataAquisicao,c.notas);
        estado = c.estado;
        // A fotografia só é substituída por inteiro e o getter devolve uma cópia.
        fotografia = c.fotografia;
    }
    public int getId() { return id; }

    public String getNome() { return nome; }

    public String getColecao() { return colecao; }

    public String getNumero() { return numero; }

    public String getCategoria() { return categoria; }

    public String getConservacao() { return conservacao; }

    public String getLocalizacao() { return localizacao; }

    public String getOrigem() { return origem; }

    public String getNotas() { return notas; }

    public double getPreco() { return preco; }

    public LocalDate getDataAquisicao() { return dataAquisicao; }

    public String getEstado() { return estado; }

    public void setNome(String v) { nome = Validacao.texto(v,"Nome"); }

    public void setColecao(String v) { colecao = Validacao.texto(v,"Coleção"); }

    public void setNumero(String v) { numero = Validacao.texto(v,"Número"); }

    public void setCategoria(String v) { categoria = Validacao.texto(v,"Categoria"); }

    public void setConservacao(String v) { conservacao = Validacao.texto(v,"Conservação"); }

    public void setLocalizacao(String v) { localizacao = Validacao.texto(v,"Localização"); }

    public void setOrigem(String v) { origem = Validacao.texto(v,"Origem"); }

    public void setNotas(String v) { notas = v == null ? "" : v.trim(); }

    public void setPreco(double v) {
        if (!Double.isFinite(v) || v < 0) throw new IllegalArgumentException("Preço inválido.");
        preco = v;
    }
    
    public void setDataAquisicao(LocalDate v) { dataAquisicao = Validacao.dataPassada(v,"Aquisição"); }

    // Só a gestão altera o estado. A interface trabalha sobre cópias.
    void setEstado(String v) {

        if (!DISPONIVEL.equals(v) && !EMPRESTADO.equals(v) && !DESAPARECIDO.equals(v))
            throw new IllegalArgumentException("Estado inválido.");
        estado = v;
    }
    
    @Override public Cromo clone() { return new Cromo(this); }
    @Override public String toString() { return "#" + id + " — " + nome + " | " + colecao + " / " + numero; }
}
