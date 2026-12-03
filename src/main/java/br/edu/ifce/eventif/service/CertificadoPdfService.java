package br.edu.ifce.eventif.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import br.edu.ifce.eventif.model.Inscricao;

@Service
public class CertificadoPdfService {

    private static final DateTimeFormatter DATA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color VERDE_IFCE = new Color(21, 128, 61);

    public byte[] gerarPdf(CertificadoDados dados) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 48, 48, 42, 42);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font fonteInstituicao = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, VERDE_IFCE);
            Font fonteTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, Color.DARK_GRAY);
            Font fonteCorpo = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.BLACK);
            Font fonteCorpoNegrito = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
            Font fonteSecao = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
            Font fonteTabelaCabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            Font fonteTabelaItem = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font fonteRodape = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);

            Paragraph instituicao = new Paragraph(
                    "INSTITUTO FEDERAL DO CEARÁ - CAMPUS MARACANAÚ", fonteInstituicao);
            instituicao.setAlignment(Element.ALIGN_CENTER);
            instituicao.setSpacingAfter(6);
            document.add(instituicao);

            Paragraph titulo = new Paragraph("CERTIFICADO DE PARTICIPAÇÃO", fonteTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(18);
            document.add(titulo);

            String periodoEvento = dados.evento().getDataInicio().format(DATA_FORMATTER)
                    + " a "
                    + dados.evento().getDataFim().format(DATA_FORMATTER);

            Paragraph textoPrincipal = new Paragraph();
            textoPrincipal.setAlignment(Element.ALIGN_CENTER);
            textoPrincipal.setLeading(20);
            textoPrincipal.setSpacingAfter(18);
            textoPrincipal.add(new Phrase("Certificamos que ", fonteCorpo));
            textoPrincipal.add(new Phrase(dados.participante().getNome(), fonteCorpoNegrito));
            textoPrincipal.add(new Phrase(" participou do evento ", fonteCorpo));
            textoPrincipal.add(new Phrase(dados.evento().getTitulo(), fonteCorpoNegrito));
            textoPrincipal.add(new Phrase(", realizado em ", fonteCorpo));
            textoPrincipal.add(new Phrase(dados.evento().getLocal(), fonteCorpoNegrito));
            textoPrincipal.add(new Phrase(" no período de ", fonteCorpo));
            textoPrincipal.add(new Phrase(periodoEvento, fonteCorpoNegrito));
            textoPrincipal.add(new Phrase(", com carga horária total de ", fonteCorpo));
            textoPrincipal.add(new Phrase(dados.cargaHorariaTotal() + " horas", fonteCorpoNegrito));
            textoPrincipal.add(new Phrase(" nas atividades com presença confirmada.", fonteCorpo));
            document.add(textoPrincipal);

            Paragraph subtitulo = new Paragraph("ATIVIDADES COM PRESENÇA CONFIRMADA", fonteSecao);
            subtitulo.setAlignment(Element.ALIGN_CENTER);
            subtitulo.setSpacingAfter(8);
            document.add(subtitulo);

            PdfPTable tabela = new PdfPTable(2);
            tabela.setWidthPercentage(75);
            tabela.setHorizontalAlignment(Element.ALIGN_CENTER);
            tabela.setWidths(new float[] {4.5f, 1.2f});
            tabela.setSpacingAfter(18);

            PdfPCell cabecalhoAtividade = new PdfPCell(new Phrase("Atividade", fonteTabelaCabecalho));
            cabecalhoAtividade.setBackgroundColor(VERDE_IFCE);
            cabecalhoAtividade.setPadding(6);
            cabecalhoAtividade.setBorder(Rectangle.NO_BORDER);

            PdfPCell cabecalhoCarga = new PdfPCell(new Phrase("Carga Horária", fonteTabelaCabecalho));
            cabecalhoCarga.setBackgroundColor(VERDE_IFCE);
            cabecalhoCarga.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cabecalhoCarga.setPadding(6);
            cabecalhoCarga.setBorder(Rectangle.NO_BORDER);

            tabela.addCell(cabecalhoAtividade);
            tabela.addCell(cabecalhoCarga);

            for (Inscricao inscricao : dados.presencas()) {
                String descricaoAtividade = inscricao.getAtividade().getTitulo()
                        + " (" + inscricao.getAtividade().getTipo() + ")";

                PdfPCell celulaAtividade = new PdfPCell(new Phrase(descricaoAtividade, fonteTabelaItem));
                celulaAtividade.setPadding(6);
                celulaAtividade.setBorderColor(Color.LIGHT_GRAY);

                PdfPCell celulaCarga = new PdfPCell(
                        new Phrase(inscricao.getAtividade().getCargaHoraria() + "h", fonteTabelaItem));
                celulaCarga.setHorizontalAlignment(Element.ALIGN_RIGHT);
                celulaCarga.setPadding(6);
                celulaCarga.setBorderColor(Color.LIGHT_GRAY);

                tabela.addCell(celulaAtividade);
                tabela.addCell(celulaCarga);
            }
            document.add(tabela);

            String dataEmissao = LocalDate.now().format(DATA_FORMATTER);
            Paragraph rodape = new Paragraph(
                    "Maracanaú - CE, emitido em " + dataEmissao, fonteRodape);
            rodape.setAlignment(Element.ALIGN_CENTER);
            document.add(rodape);

            document.close();
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao gerar o PDF do certificado.", ex);
        }

        return out.toByteArray();
    }
}