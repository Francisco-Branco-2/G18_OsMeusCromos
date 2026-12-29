package pt.ubi.cromos;
import java.io.File;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

/** A interface recolhe dados; as regras ficam em GestorCromos. */
public class Controlador {
    @FXML private TabPane paginas;
    @FXML private Tab ficha;
    @FXML private Label tituloFicha;
    @FXML private ImageView fotoFicha;
    @FXML private Button botaoFoto;
    @FXML private GridPane camposFicha;
    private int idFicha;
    @FXML private TableView<Cromo> tabela;
    @FXML private TableView<Emprestimo> tabelaEmprestimos;
    @FXML private TableView<Movimento> tabelaHistorico;
    @FXML private TextField pesquisa,nome,colecao,numero,categoria,localizacao,origem,preco;
    /** O valor nulo representa a pesquisa em todas as categorias, mesmo que exista uma categoria com o nome «Todas». */
    private record OpcaoCategoria(String categoria) {
        @Override public String toString() {
            return categoria == null ? "Todas as categorias" : "Categoria: " + categoria;
        }
    }
    private static final OpcaoCategoria TODAS = new OpcaoCategoria(null);
    @FXML private ComboBox<OpcaoCategoria> filtroCategoria;
    @FXML private ComboBox<String> filtroEstado,conservacao;
    @FXML private CheckBox soRepetidos;
    @FXML private DatePicker aquisicao;
    @FXML private TextArea notas;
    @FXML private Label total,disponiveis,emprestados,desaparecidos,mensagem,tituloFormulario,ficheiroLabel;
    @FXML private Button guardar;
    private GestorCromos gestor;
    private FicheiroDados dados;
    private int idEdicao=0;
    private boolean bloqueado=false;

    @FXML public void initialize() {
        dados=new FicheiroDados(new File(System.getProperty("cromos.dados","dados/cromos.dat")));
        configurarTabelas();
        conservacao.getItems().addAll("Novo","Muito bom","Bom","Usado","Danificado");
        filtroEstado.getItems().addAll("Todos",Cromo.DISPONIVEL,Cromo.EMPRESTADO,Cromo.DESAPARECIDO);
        filtroEstado.setValue("Todos");
        try {
            dados.abrirSessao();
            gestor=dados.carregar();
        }
        catch (Exception e) {
            gestor=new GestorCromos(); bloqueado=true;
            mensagem.setText("ERRO AO ABRIR: "+e.getMessage()+" — gravação bloqueada.");
        }
        ficheiroLabel.setText(dados.getFicheiro().getAbsolutePath());
        atualizar(); novo(); paginas.setDisable(bloqueado); guardar.setDisable(bloqueado);
    }
    public void fecharSessao() throws IOException {
        dados.fecharSessao();
    }

    private <T> void coluna(TableView<T> tabela,String titulo,String atributo,int largura) {
        TableColumn<T,Object> c=new TableColumn<T,Object>(titulo);
        c.setCellValueFactory(new PropertyValueFactory<T,Object>(atributo));
        c.setPrefWidth(largura); tabela.getColumns().add(c);
    }
    private void configurarTabelas() {
        coluna(tabela,"ID","id",55); coluna(tabela,"Nome","nome",160);
        coluna(tabela,"Coleção","colecao",150); coluna(tabela,"N.º","numero",65);
        coluna(tabela,"Categoria","categoria",100); coluna(tabela,"Estado","estado",110);
        coluna(tabela,"Localização","localizacao",130); coluna(tabela,"Conservação","conservacao",100);
        coluna(tabela,"Aquisição","dataAquisicao",100); coluna(tabela,"Preço (€)","preco",85);
        coluna(tabela,"Origem","origem",120); coluna(tabela,"Notas","notas",180);
        ficha.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty().isNull());
        coluna(tabelaEmprestimos,"ID","id",55); coluna(tabelaEmprestimos,"Cromo ID","cromoId",85);
        coluna(tabelaEmprestimos,"Pessoa","pessoa",180); coluna(tabelaEmprestimos,"Contacto","contacto",150);
        coluna(tabelaEmprestimos,"Início","inicio",110); coluna(tabelaEmprestimos,"Prazo","prazo",110);
        coluna(tabelaEmprestimos,"Devolução","devolucao",110); coluna(tabelaEmprestimos,"Situação","situacao",100);
        tabelaEmprestimos.setPlaceholder(new Label("Os empréstimos e as devoluções aparecerão aqui."));
        coluna(tabelaHistorico,"Data","data",110); coluna(tabelaHistorico,"Cromo ID","cromoId",90);
        coluna(tabelaHistorico,"Operação","tipo",150); coluna(tabelaHistorico,"Descrição","descricao",650);
        tabelaHistorico.setPlaceholder(new Label("O histórico é criado automaticamente ao registar operações."));
    }
    private void atualizar() {
        OpcaoCategoria anterior=filtroCategoria.getValue();
        filtroCategoria.getItems().clear(); filtroCategoria.getItems().add(TODAS);
        ArrayList<String> categorias = gestor.getCategorias();
        for (int i = 0; i < categorias.size(); i++) {
            filtroCategoria.getItems().add(new OpcaoCategoria(categorias.get(i)));
        }
        if (anterior!=null && filtroCategoria.getItems().contains(anterior)) filtroCategoria.setValue(anterior);
        else filtroCategoria.setValue(TODAS);
        filtrar();
        if (ficha.isSelected()) atualizarFicha();
        tabelaEmprestimos.getItems().setAll(gestor.getEmprestimos());
        tabelaHistorico.getItems().setAll(gestor.getMovimentos());
        total.setText(""+gestor.contar(null)); disponiveis.setText(""+gestor.contar(Cromo.DISPONIVEL));
        emprestados.setText(""+gestor.contar(Cromo.EMPRESTADO)); desaparecidos.setText(""+gestor.contar(Cromo.DESAPARECIDO));
    }
    @FXML private void filtrar() {
        if(gestor==null) return;
        String cat=filtroCategoria.getValue().categoria();
        String est=filtroEstado.getValue();
        if("Todos".equals(est)) est=null;
        Cromo anterior = tabela.getSelectionModel().getSelectedItem();
        tabela.setPlaceholder(new Label(gestor.contar(null) == 0 ? "Regista o primeiro exemplar."
            : "Nenhum exemplar corresponde à pesquisa. Usa Limpar para ver a coleção."));
        tabela.getItems().setAll(gestor.pesquisar(pesquisa.getText(),cat,est,soRepetidos.isSelected()));
        if (anterior != null) {
            for (int i = 0; i < tabela.getItems().size(); i++) {
                if (tabela.getItems().get(i).getId() == anterior.getId()) {
                    tabela.getSelectionModel().select(i);
                    break;
                }
            }
        }
    }
    @FXML private void limparFiltros() {
        pesquisa.clear(); filtroCategoria.setValue(TODAS); filtroEstado.setValue("Todos");
        soRepetidos.setSelected(false); filtrar();
    }
    @FXML private void novo() {
        idEdicao=0; tituloFormulario.setText("Registar aquisição"); guardar.setText("Adicionar exemplar");
        nome.clear(); colecao.clear(); numero.clear(); categoria.clear(); localizacao.clear();
        origem.clear(); preco.setText("0.00"); conservacao.setValue("Bom"); aquisicao.setValue(LocalDate.now()); notas.clear();
    }
    private Cromo selecionado() {
        Cromo c=tabela.getSelectionModel().getSelectedItem();
        if(c==null) throw new IllegalArgumentException("Seleciona primeiro um cromo no catálogo.");
        return c;
    }
    @FXML private void inspecionar() {
        try {
            selecionado();
            paginas.getSelectionModel().select(ficha);
        } catch (IllegalArgumentException e) {
            erro(e);
        }
    }

    @FXML private void atualizarFicha() {
        if (ficha != null && ficha.isSelected()) {
            Cromo c = tabela.getSelectionModel().getSelectedItem();
            if (c != null) {
                idFicha = c.getId();
                mostrarFicha(c);
            }
        }
    }

    private void campoFicha(int linha, String nomeCampo, String valor) {
        Label texto = new Label(valor);
        texto.setWrapText(true);
        camposFicha.addRow(linha, new Label(nomeCampo), texto);
    }

    private void mostrarFicha(Cromo c) {
        tituloFicha.setText("#" + c.getId() + " — " + c.getNome());
        camposFicha.getChildren().clear();
        campoFicha(0, "Coleção", c.getColecao());
        campoFicha(1, "Número", c.getNumero());
        campoFicha(2, "Categoria", c.getCategoria());
        campoFicha(3, "Conservação", c.getConservacao());
        campoFicha(4, "Estado", c.getEstado());
        campoFicha(5, "Localização habitual", c.getLocalizacao());
        campoFicha(6, "Origem", c.getOrigem());
        campoFicha(7, "Data de aquisição", c.getDataAquisicao().toString());
        campoFicha(8, "Preço", c.getPreco() + " €");
        campoFicha(9, "Notas", c.getNotas());
        byte[] dadosFoto = c.getFotografia();
        fotoFicha.setImage(dadosFoto == null ? null : imagem(dadosFoto));
        botaoFoto.setText(dadosFoto == null ? "Adicionar fotografia" : "Substituir fotografia");
    }

    private Image imagem(byte[] bytes) {
        return new Image(new ByteArrayInputStream(bytes), 280, 300, true, true);
    }

    @FXML private void escolherFotografia() {
        try {
            permitirAlteracao();
            FileChooser escolha = new FileChooser();
            escolha.setTitle("Escolher fotografia do cromo");
            escolha.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Fotografias PNG ou JPEG", "*.png", "*.jpg", "*.jpeg", "*.PNG", "*.JPG", "*.JPEG"));
            File ficheiro = escolha.showOpenDialog(paginas.getScene().getWindow());
            if (ficheiro == null) return;
            int limite = 10 * 1024 * 1024;
            byte[] bytes;
            try (FileInputStream entrada = new FileInputStream(ficheiro)) {
                bytes = entrada.readNBytes(limite + 1);
            }
            if (bytes.length > limite) throw new IOException("Escolhe uma fotografia até 10 MiB.");
            if (imagem(bytes).isError()) throw new IOException("Não foi possível ler a fotografia.");
            GestorCromos anterior = gestor.clone();
            gestor.guardarFotografia(idFicha, bytes);
            gravar(anterior);
        } catch (IOException | IllegalArgumentException e) {
            erro(e);
        }
    }

    @FXML private void editar() {
        try {
            Cromo c=selecionado(); idEdicao=c.getId();
            tituloFormulario.setText("Editar exemplar #"+idEdicao); guardar.setText("Guardar alterações");
            nome.setText(c.getNome()); colecao.setText(c.getColecao()); numero.setText(c.getNumero());
            categoria.setText(c.getCategoria()); conservacao.setValue(c.getConservacao());
            localizacao.setText(c.getLocalizacao()); origem.setText(c.getOrigem());
            preco.setText(""+c.getPreco()); aquisicao.setValue(c.getDataAquisicao()); notas.setText(c.getNotas());
        } catch(Exception e) { erro(e); }
    }
    private void permitirAlteracao() {
        if(bloqueado) throw new IllegalArgumentException("Gravação bloqueada após erro de leitura. Recupera o ficheiro e reinicia a aplicação.");
    }
    /** Guarda o catálogo e atualiza o ecrã. Uma falha de escrita repõe a cópia anterior em memória. */
    private boolean gravar(GestorCromos anterior) {
        try {
            dados.guardar(gestor);
        } catch (java.io.IOException e) {
            gestor=anterior;
            erro(e);
            return false;
        }
        try {
            atualizar();
            mensagem.setText("Alterações guardadas em "+LocalDate.now()+".");
        } catch (RuntimeException e) {
            mensagem.setText("Alterações guardadas. Reabre a aplicação para atualizar a vista.");
        }
        return true;
    }
    @FXML private void guardarCromo() {
        try {
            permitirAlteracao();
            double valor;
            try { valor=Double.parseDouble(preco.getText().trim().replace(',','.')); }
            catch(NumberFormatException e) { throw new IllegalArgumentException("Preço: introduz um número, por exemplo 1,50."); }
            Cromo c=new Cromo(idEdicao,nome.getText(),colecao.getText(),numero.getText(),categoria.getText(),
                conservacao.getValue(),localizacao.getText(),origem.getText(),valor,aquisicao.getValue(),notas.getText());
            GestorCromos anterior=gestor.clone();
            if(idEdicao==0) gestor.adicionar(c); else gestor.editar(c);
            if(gravar(anterior)) novo();
        } catch(Exception e) { erro(e); }
    }
    private Dialog<ButtonType> dialogo(String titulo,GridPane grelha) {
        Dialog<ButtonType> d=new Dialog<ButtonType>(); d.setTitle(titulo);
        d.initOwner(tabela.getScene().getWindow()); d.getDialogPane().setContent(grelha);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        d.getDialogPane().getStylesheets().add(Main.class.getResource("estilo.css").toExternalForm());
        return d;
    }
    private GridPane grelha() { GridPane g=new GridPane(); g.setHgap(15); g.setVgap(12); return g; }
    private boolean confirmado(Dialog<ButtonType> d) {
        Optional<ButtonType> resposta=d.showAndWait();
        return resposta.isPresent() && resposta.get()==ButtonType.OK;
    }
    @FXML private void emprestar() {
        try {
            permitirAlteracao(); Cromo c=selecionado();
            if(!Cromo.DISPONIVEL.equals(c.getEstado())) throw new IllegalArgumentException("Este exemplar não está disponível.");
            TextField pessoa=new TextField(), contacto=new TextField();
            DatePicker inicio=new DatePicker(LocalDate.now()), prazo=new DatePicker(LocalDate.now().plusDays(7));
            GridPane g=grelha(); g.addRow(0,new Label("Pessoa *"),pessoa); g.addRow(1,new Label("Contacto"),contacto);
            g.addRow(2,new Label("Data *"),inicio); g.addRow(3,new Label("Prazo *"),prazo);
            if(!confirmado(dialogo("Emprestar "+c.getNome()+" (#"+c.getId()+")",g))) return;
            GestorCromos anterior=gestor.clone();
            gestor.emprestar(c.getId(),pessoa.getText(),contacto.getText(),inicio.getValue(),prazo.getValue()); gravar(anterior);
        } catch(Exception e) { erro(e); }
    }
    @FXML private void devolver() {
        try { permitirAlteracao(); devolverId(selecionado().getId()); } catch(Exception e) { erro(e); }
    }
    @FXML private void devolverEmprestimo() {
        try {
            permitirAlteracao(); Emprestimo e=tabelaEmprestimos.getSelectionModel().getSelectedItem();
            if(e==null || !e.isAtivo()) throw new IllegalArgumentException("Seleciona um empréstimo ativo.");
            devolverId(e.getCromoId());
        } catch(Exception e) { erro(e); }
    }
    private void devolverId(int id) {
        if(!Cromo.EMPRESTADO.equals(gestor.procurar(id).getEstado())) throw new IllegalArgumentException("O cromo não está emprestado.");
        DatePicker data=new DatePicker(LocalDate.now()); GridPane g=grelha(); g.addRow(0,new Label("Data da devolução"),data);
        if(!confirmado(dialogo("Registar devolução — #"+id,g))) return;
        GestorCromos anterior=gestor.clone(); gestor.devolver(id,data.getValue()); gravar(anterior);
    }
    @FXML private void desaparecer() { mudarPresenca(false); }
    @FXML private void recuperar() { mudarPresenca(true); }
    private void mudarPresenca(boolean recuperar) {
        try {
            permitirAlteracao(); Cromo c=selecionado();
            String esperado=recuperar ? Cromo.DESAPARECIDO : Cromo.DISPONIVEL;
            if(!esperado.equals(c.getEstado())) throw new IllegalArgumentException("O exemplar tem de estar no estado: "+esperado);
            DatePicker data=new DatePicker(LocalDate.now()); TextField detalhe=new TextField();
            GridPane g=grelha(); g.addRow(0,new Label("Data *"),data);
            g.addRow(1,new Label(recuperar ? "Localização *" : "Motivo / observação *"),detalhe);
            if(!confirmado(dialogo((recuperar ? "Recuperar" : "Registar desaparecimento")+" — #"+c.getId(),g))) return;
            GestorCromos anterior=gestor.clone();
            if(recuperar) gestor.recuperar(c.getId(),data.getValue(),detalhe.getText());
            else gestor.desaparecer(c.getId(),data.getValue(),detalhe.getText());
            if (gravar(anterior) && recuperar && idEdicao == c.getId()) {
                localizacao.setText(gestor.procurar(idEdicao).getLocalizacao());
            }
        } catch(Exception e) { erro(e); }
    }
    @FXML private void ajuda() {
        Alert a=new Alert(Alert.AlertType.INFORMATION); a.setTitle("G18 · Ajuda"); a.setHeaderText("Os meus cromos");
        a.setContentText("1. Regista cada exemplar no formulário. Repetidos têm IDs diferentes.\n"
            +"2. Pesquisa por nome, coleção, número, categoria ou localização e clica em Pesquisar.\n"
            +"3. Seleciona uma linha para editar, emprestar ou registar desaparecimento.\n"
            +"4. Consulta empréstimos e histórico nos separadores.\n"
            +"As alterações são guardadas automaticamente. As datas dos movimentos devem respeitar a ordem do histórico.\n"
            +"O catálogo inclui os desaparecidos para preservar o histórico. Usa o filtro Estado para os distinguir.");
        a.initOwner(tabela.getScene().getWindow()); a.showAndWait();
    }
    private void erro(Exception e) {
        mensagem.setText("Não concluído: "+e.getMessage());
        Alert a=new Alert(Alert.AlertType.ERROR); a.setTitle("Verificar dados"); a.setHeaderText("Não foi possível concluir a operação");
        a.setContentText(e.getMessage());
        if(tabela.getScene()!=null) a.initOwner(tabela.getScene().getWindow());
        a.showAndWait();
    }
}
